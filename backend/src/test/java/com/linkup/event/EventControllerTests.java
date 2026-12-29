package com.linkup.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import com.linkup.catalog.CatalogItemKind;
import com.linkup.catalog.CatalogUnavailableException;
import com.linkup.config.SecurityConfig;
import com.linkup.event.EventDetails.EventItem;
import com.linkup.event.EventDetails.EventParticipant;
import com.linkup.event.EventDetails.EventTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.server.ResponseStatusException;

@Import(SecurityConfig.class)
@WebMvcTest(EventController.class)
class EventControllerTests {

	private static final String GOOGLE_ID = "110169484474386276334";

	private static final UUID INVITE_CODE = UUID.fromString("3f0c8a52-6f0b-4a43-9f3e-0d8f0a4b7c11");

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private EventService eventService;

	@Test
	void createsTheEventOfTheLoggedInUser() {
		LocalDate date = LocalDate.of(2999, 12, 31);
		given(eventService.create("google", GOOGLE_ID, new NewEvent(date, null, List.of())))
			.willReturn(Optional.of(new CreatedEvent(7, INVITE_CODE, date, EventStatus.VOTING)));

		assertThat(post("{\"date\": \"2999-12-31\"}").with(googleLogin()).with(csrf())).hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.isStrictlyEqualTo("""
					{
						"id": 7,
						"inviteCode": "3f0c8a52-6f0b-4a43-9f3e-0d8f0a4b7c11",
						"date": "2999-12-31",
						"status": "VOTING"
					}
					""");
	}

	@Test
	void acceptsTheSuggestionsUpToTheLimitOfEachType() {
		LocalDate date = LocalDate.of(2999, 12, 31);
		NewEvent newEvent = new NewEvent(date, LocalTime.of(20, 30),
				List.of(new NewSuggestedItem(CatalogItemKind.MOVIE, 1), new NewSuggestedItem(CatalogItemKind.MOVIE, 2),
						new NewSuggestedItem(CatalogItemKind.SERIES, 1), new NewSuggestedItem(CatalogItemKind.GAME, 1),
						new NewSuggestedItem(CatalogItemKind.GAME, 2), new NewSuggestedItem(CatalogItemKind.GAME, 3)));
		given(eventService.create("google", GOOGLE_ID, newEvent))
			.willReturn(Optional.of(new CreatedEvent(7, INVITE_CODE, date, EventStatus.VOTING)));

		assertThat(post("""
				{
					"date": "2999-12-31",
					"suggestedTime": "20:30",
					"suggestedItems": [
						{"kind": "MOVIE", "externalId": 1},
						{"kind": "MOVIE", "externalId": 2},
						{"kind": "SERIES", "externalId": 1},
						{"kind": "GAME", "externalId": 1},
						{"kind": "GAME", "externalId": 2},
						{"kind": "GAME", "externalId": 3}
					]
				}
				""").with(googleLogin()).with(csrf())).hasStatus(HttpStatus.CREATED);
	}

	@Test
	void acceptsTheCurrentDayOfTheLastTimeZoneOnAServerInTheFirstOne() {
		LocalDate today = LocalDate.now(ZoneOffset.ofHours(-12));
		given(eventService.create("google", GOOGLE_ID, new NewEvent(today, null, List.of())))
			.willReturn(Optional.of(new CreatedEvent(7, INVITE_CODE, today, EventStatus.VOTING)));

		TimeZone defaultTimeZone = TimeZone.getDefault();
		TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"));
		try {
			assertThat(post("{\"date\": \"" + today + "\"}").with(googleLogin()).with(csrf()))
				.hasStatus(HttpStatus.CREATED);
		}
		finally {
			TimeZone.setDefault(defaultTimeZone);
		}
	}

	@Test
	void rejectsADayThatHasPassedInEveryTimeZone() {
		LocalDate yesterday = LocalDate.now(ZoneOffset.ofHours(-12)).minusDays(1);

		assertThat(post("{\"date\": \"" + yesterday + "\"}").with(googleLogin()).with(csrf()))
			.hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		verifyNoInteractions(eventService);
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "{}", "{\"date\": null}", "{\"date\": \"\"}", "{\"date\": \"31/12/2999\"}",
			"{\"date\": \"2999-02-30\"}" })
	void rejectsAnEventWithoutAValidDate(String body) {
		assertThat(post(body).with(googleLogin()).with(csrf())).hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		verifyNoInteractions(eventService);
	}

	@ParameterizedTest
	@ValueSource(strings = { "\"24:00\"", "\"25:00\"", "\"8:30\"", "\"20:30:15\"", "\"noite\"", "2030",
			"[20, 30, 15]" })
	void rejectsAnInvalidSuggestedTime(String time) {
		assertThat(post("{\"date\": \"2999-12-31\", \"suggestedTime\": %s}".formatted(time)).with(googleLogin())
			.with(csrf())).hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		verifyNoInteractions(eventService);
	}

	@ParameterizedTest
	@ValueSource(strings = { "null", "{}", "{\"kind\": \"MOVIE\"}", "{\"externalId\": 1}",
			"{\"kind\": \"MOVIE\", \"externalId\": 0}", "{\"kind\": \"BOOK\", \"externalId\": 1}",
			"{\"kind\": \"MOVIE\", \"externalId\": 1}, {\"kind\": \"MOVIE\", \"externalId\": 1}",
			"""
					{"kind": "MOVIE", "externalId": 1}, {"kind": "MOVIE", "externalId": 2},
					{"kind": "SERIES", "externalId": 3}, {"kind": "SERIES", "externalId": 4}
					""",
			"""
					{"kind": "GAME", "externalId": 1}, {"kind": "GAME", "externalId": 2},
					{"kind": "GAME", "externalId": 3}, {"kind": "GAME", "externalId": 4}
					""" })
	void rejectsInvalidSuggestedItems(String items) {
		assertThat(post("{\"date\": \"2999-12-31\", \"suggestedItems\": [%s]}".formatted(items)).with(googleLogin())
			.with(csrf())).hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		verifyNoInteractions(eventService);
	}

	@Test
	void reportsAnUnavailableCatalog() {
		given(eventService.create(any(), any(), any())).willThrow(new CatalogUnavailableException("secret detail"));

		assertThat(post("{\"date\": \"2999-12-31\", \"suggestedItems\": [{\"kind\": \"MOVIE\", \"externalId\": 603}]}")
			.with(googleLogin())
			.with(csrf())).hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyText()
			.doesNotContain("secret detail");
	}

	@Test
	void asksForANewLoginWhenTheUserNoLongerExists() {
		given(eventService.create("google", GOOGLE_ID, new NewEvent(LocalDate.of(2999, 12, 31), null, List.of())))
			.willReturn(Optional.empty());

		assertThat(post("{\"date\": \"2999-12-31\"}").with(googleLogin()).with(csrf()))
			.hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void requiresTheLogin() {
		assertThat(post("{\"date\": \"2999-12-31\"}").with(csrf())).hasStatus(HttpStatus.UNAUTHORIZED);
		verifyNoInteractions(eventService);
	}

	@Test
	void requiresTheCsrfToken() {
		assertThat(post("{\"date\": \"2999-12-31\"}").with(googleLogin())).hasStatus(HttpStatus.FORBIDDEN);
		verifyNoInteractions(eventService);
	}

	@Test
	void returnsTheEventToWhoJoins() {
		EventDetails event = new EventDetails(LocalDate.of(2999, 12, 31), true,
				List.of(new EventParticipant("Nelly", "https://avatar/nelly.png"), new EventParticipant("Phibi", null)),
				List.of(new EventItem(CatalogItemKind.MOVIE, 603, "Matrix", 1999, "https://image/poster", "Nelly"),
						new EventItem(CatalogItemKind.GAME, 212089, "Lethal Company", null, null, "Phibi")),
				List.of(new EventTime(LocalTime.of(20, 30), "Phibi")));
		given(eventService.join("google", GOOGLE_ID, INVITE_CODE)).willReturn(Optional.of(event));

		assertThat(join(INVITE_CODE.toString()).with(googleLogin()).with(csrf())).hasStatusOk()
			.bodyJson()
			.isStrictlyEqualTo("""
					{
						"date": "2999-12-31",
						"createdByCurrentUser": true,
						"participants": [
							{"name": "Nelly", "avatarUrl": "https://avatar/nelly.png"},
							{"name": "Phibi", "avatarUrl": null}
						],
						"suggestedItems": [
							{
								"kind": "MOVIE",
								"externalId": 603,
								"title": "Matrix",
								"releaseYear": 1999,
								"imageUrl": "https://image/poster",
								"suggestedBy": "Nelly"
							},
							{
								"kind": "GAME",
								"externalId": 212089,
								"title": "Lethal Company",
								"releaseYear": null,
								"imageUrl": null,
								"suggestedBy": "Phibi"
							}
						],
						"suggestedTimes": [
							{"time": "20:30", "suggestedBy": "Phibi"}
						]
					}
					""");
	}

	@Test
	void rejectsAnInviteCodeThatIsNotAUuid() {
		assertThat(join("7").with(googleLogin()).with(csrf())).hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		verifyNoInteractions(eventService);
	}

	@Test
	void reportsAnUnknownInviteCode() {
		given(eventService.join("google", GOOGLE_ID, INVITE_CODE))
			.willThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

		assertThat(join(INVITE_CODE.toString()).with(googleLogin()).with(csrf())).hasStatus(HttpStatus.NOT_FOUND)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
	}

	@Test
	void asksForANewLoginToJoinWhenTheUserNoLongerExists() {
		given(eventService.join("google", GOOGLE_ID, INVITE_CODE)).willReturn(Optional.empty());

		assertThat(join(INVITE_CODE.toString()).with(googleLogin()).with(csrf())).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void requiresTheLoginToJoin() {
		assertThat(join(INVITE_CODE.toString()).with(csrf())).hasStatus(HttpStatus.UNAUTHORIZED);
		verifyNoInteractions(eventService);
	}

	@Test
	void requiresTheCsrfTokenToJoin() {
		assertThat(join(INVITE_CODE.toString()).with(googleLogin())).hasStatus(HttpStatus.FORBIDDEN);
		verifyNoInteractions(eventService);
	}

	private MockMvcRequestBuilder join(String inviteCode) {
		return mvc.post().uri("/events/{inviteCode}/participants", inviteCode);
	}

	private MockMvcRequestBuilder post(String body) {
		return mvc.post().uri("/events").contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private static RequestPostProcessor googleLogin() {
		OAuth2User user = new DefaultOAuth2User(AuthorityUtils.NO_AUTHORITIES, Map.of("sub", GOOGLE_ID), "sub");
		return authentication(new OAuth2AuthenticationToken(user, user.getAuthorities(), "google"));
	}

}
