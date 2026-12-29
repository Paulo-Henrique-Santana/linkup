package com.linkup.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import com.linkup.TestcontainersConfiguration;
import com.linkup.catalog.CatalogGameDetails;
import com.linkup.catalog.CatalogItemKind;
import com.linkup.catalog.CatalogService;
import com.linkup.catalog.CatalogWatchDetails;
import com.linkup.event.EventDetails.EventItem;
import com.linkup.event.EventDetails.EventParticipant;
import com.linkup.event.EventDetails.EventTime;
import com.linkup.user.AppUser;
import com.linkup.user.UserService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, EventService.class, EventMapperImpl.class })
class EventServiceTests {

	private static final LocalDate DATE = LocalDate.of(2026, 12, 31);

	private static final NewSuggestedItem MOVIE = new NewSuggestedItem(CatalogItemKind.MOVIE, 603);

	private static final NewSuggestedItem GAME = new NewSuggestedItem(CatalogItemKind.GAME, 212089);

	@Autowired
	private EventService service;

	@Autowired
	private JdbcClient jdbcClient;

	@Autowired
	private TestEntityManager entityManager;

	@MockitoBean
	private UserService userService;

	@MockitoBean
	private CatalogService catalogService;

	@Test
	void savesTheEventOpenForVotingWithItsCreator() {
		long creatorId = logIn();

		CreatedEvent event = create(new NewEvent(DATE, null, List.of())).orElseThrow();

		assertThat(event).isEqualTo(new CreatedEvent(event.id(), event.inviteCode(), DATE, EventStatus.VOTING));
		assertThat(rows("select id, invite_code, date::text, status, creator_id from event"))
			.containsExactly(Map.of("id", event.id(), "invite_code", event.inviteCode(), "date", "2026-12-31", "status",
					"VOTING", "creator_id", creatorId));
		assertThat(rows("select event_id, user_id from participant"))
			.containsExactly(Map.of("event_id", event.id(), "user_id", creatorId));
		assertThat(rows("select id from suggested_item")).isEmpty();
		assertThat(rows("select id from suggested_time")).isEmpty();
	}

	@Test
	void savesTheItemsSuggestedByTheCreatorWithTheDataOfTheCatalog() {
		long creatorId = logIn();
		given(catalogService.findDetails(CatalogItemKind.GAME, 212089))
			.willReturn(Optional.of(new CatalogGameDetails("Lethal Company", 2023, "https://image/cover", null, null, 0,
					List.of(), List.of(), List.of(), null, List.of(), null, List.of())));
		given(catalogService.findDetails(CatalogItemKind.MOVIE, 603))
			.willReturn(Optional.of(new CatalogWatchDetails("Matrix", null, null, null, null, 0, List.of(), null, null,
					null, null, null)));

		long eventId = create(new NewEvent(DATE, null, List.of(GAME, MOVIE))).orElseThrow().id();

		assertThat(rows("""
				select event_id, kind, external_id, title, coalesce(release_year, 0) as release_year,
					coalesce(image_url, '') as image_url, suggested_by_id
				from suggested_item
				order by id
				""")).containsExactly(
				Map.of("event_id", eventId, "kind", "GAME", "external_id", 212089L, "title", "Lethal Company",
						"release_year", 2023, "image_url", "https://image/cover", "suggested_by_id", creatorId),
				Map.of("event_id", eventId, "kind", "MOVIE", "external_id", 603L, "title", "Matrix", "release_year", 0,
						"image_url", "", "suggested_by_id", creatorId));
	}

	@Test
	void savesTheTimeSuggestedByTheCreator() {
		long creatorId = logIn();

		long eventId = create(new NewEvent(DATE, LocalTime.of(0, 30), List.of())).orElseThrow().id();

		assertThat(rows("select event_id, time::text, suggested_by_id from suggested_time"))
			.containsExactly(Map.of("event_id", eventId, "time", "00:30:00", "suggested_by_id", creatorId));
	}

	@Test
	void savesNothingWhenAnItemIsNotInTheCatalog() {
		logIn();
		given(catalogService.findDetails(CatalogItemKind.MOVIE, 603)).willReturn(Optional.empty());

		assertThatExceptionOfType(ResponseStatusException.class)
			.isThrownBy(() -> create(new NewEvent(DATE, LocalTime.of(20, 30), List.of(MOVIE))))
			.satisfies((exception) -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
		assertThat(rows("select id from event")).isEmpty();
	}

	@Test
	void savesNothingWhenTheUserNoLongerExists() {
		given(userService.findUser("discord", "80351110224678912")).willReturn(Optional.empty());

		assertThat(create(new NewEvent(DATE, null, List.of(MOVIE)))).isEmpty();
		assertThat(rows("select id from event")).isEmpty();
		verifyNoInteractions(catalogService);
	}

	@Test
	void generatesADifferentInviteCodeForEachEvent() {
		logIn();
		NewEvent newEvent = new NewEvent(DATE, null, List.of());

		assertThat(create(newEvent).orElseThrow().inviteCode())
			.isNotEqualTo(create(newEvent).orElseThrow().inviteCode());
	}

	@Test
	void addsWhoOpensTheInviteToTheParticipants() {
		logIn();
		CreatedEvent created = create(new NewEvent(DATE, null, List.of())).orElseThrow();
		long guestId = logIn("google", "110169484474386276334", "Phibi", "https://avatar/phibi.png");

		EventDetails event = join("google", "110169484474386276334", created.inviteCode()).orElseThrow();

		assertThat(event).isEqualTo(new EventDetails(DATE, false,
				List.of(new EventParticipant("Nelly", null), new EventParticipant("Phibi", "https://avatar/phibi.png")),
				List.of(), List.of()));
		assertThat(rows("select event_id from participant where user_id = " + guestId))
			.containsExactly(Map.of("event_id", created.id()));
	}

	@Test
	void keepsOneParticipationPerPerson() {
		logIn();
		CreatedEvent created = create(new NewEvent(DATE, null, List.of())).orElseThrow();
		logIn("google", "110169484474386276334", "Phibi", null);

		join("google", "110169484474386276334", created.inviteCode());
		join("google", "110169484474386276334", created.inviteCode());
		EventDetails event = join("discord", "80351110224678912", created.inviteCode()).orElseThrow();

		assertThat(event.createdByCurrentUser()).isTrue();
		assertThat(event.participants()).extracting(EventParticipant::name).containsExactly("Nelly", "Phibi");
		assertThat(rows("select id from participant")).hasSize(2);
	}

	@Test
	void showsTheSuggestionsWithWhoMadeThem() {
		logIn();
		given(catalogService.findDetails(CatalogItemKind.GAME, 212089))
			.willReturn(Optional.of(new CatalogGameDetails("Lethal Company", 2023, "https://image/cover", null, null, 0,
					List.of(), List.of(), List.of(), null, List.of(), null, List.of())));
		given(catalogService.findDetails(CatalogItemKind.MOVIE, 603))
			.willReturn(Optional.of(new CatalogWatchDetails("Matrix", null, null, null, null, 0, List.of(), null, null,
					null, null, null)));
		CreatedEvent created = create(new NewEvent(DATE, LocalTime.of(20, 30), List.of(GAME, MOVIE))).orElseThrow();
		long guestId = logIn("google", "110169484474386276334", "Phibi", null);
		join("google", "110169484474386276334", created.inviteCode());
		jdbcClient.sql("insert into suggested_time (event_id, time, suggested_by_id) values (?, '08:00', ?)")
			.params(created.id(), guestId)
			.update();

		EventDetails event = join("google", "110169484474386276334", created.inviteCode()).orElseThrow();

		assertThat(event.suggestedItems()).containsExactly(
				new EventItem(CatalogItemKind.GAME, 212089, "Lethal Company", 2023, "https://image/cover", "Nelly"),
				new EventItem(CatalogItemKind.MOVIE, 603, "Matrix", null, null, "Nelly"));
		assertThat(event.suggestedTimes()).containsExactly(new EventTime(LocalTime.of(8, 0), "Phibi"),
				new EventTime(LocalTime.of(20, 30), "Nelly"));
	}

	@Test
	void addsNobodyWhenTheInviteCodeIsUnknown() {
		logIn();
		create(new NewEvent(DATE, null, List.of()));
		logIn("google", "110169484474386276334", "Phibi", null);

		assertThatExceptionOfType(ResponseStatusException.class)
			.isThrownBy(() -> join("google", "110169484474386276334", UUID.randomUUID()))
			.satisfies((exception) -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
		assertThat(rows("select id from participant")).hasSize(1);
	}

	@Test
	void addsNobodyWhenTheUserNoLongerExists() {
		logIn();
		CreatedEvent created = create(new NewEvent(DATE, null, List.of())).orElseThrow();
		given(userService.findUser("google", "110169484474386276334")).willReturn(Optional.empty());

		assertThat(join("google", "110169484474386276334", created.inviteCode())).isEmpty();
		assertThat(rows("select id from participant")).hasSize(1);
	}

	private Optional<EventDetails> join(String provider, String providerUserId, UUID inviteCode) {
		entityManager.flush();
		entityManager.clear();
		return service.join(provider, providerUserId, inviteCode);
	}

	private Optional<CreatedEvent> create(NewEvent newEvent) {
		return service.create("discord", "80351110224678912", newEvent);
	}

	private List<Map<String, Object>> rows(String sql) {
		return jdbcClient.sql(sql).query().listOfRows();
	}

	private long logIn() {
		return logIn("discord", "80351110224678912", "Nelly", null);
	}

	private long logIn(String provider, String providerUserId, String name, String avatarUrl) {
		long userId = jdbcClient.sql("""
				insert into app_user (provider, provider_user_id, name, avatar_url)
				values (?, ?, ?, ?)
				returning id
				""").params(provider, providerUserId, name, avatarUrl).query(Long.class).single();
		AppUser user = entityManager.find(AppUser.class, userId);
		entityManager.detach(user);
		given(userService.findUser(provider, providerUserId)).willReturn(Optional.of(user));
		return userId;
	}

}
