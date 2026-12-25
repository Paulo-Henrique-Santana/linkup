package com.linkup.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.linkup.TestcontainersConfiguration;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.client.RestTemplate;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, DiscordUserService.class })
class DiscordUserServiceTests {

	private static final String DISCORD_ID = "80351110224678912";

	private static final String USER_URL = "https://discord.com/api/users/@me";

	@Autowired
	private DiscordUserService service;

	@MockitoSpyBean
	private AppUserRepository repository;

	private MockRestServiceServer server;

	@BeforeEach
	@SuppressWarnings("removal")
	void setUp() {
		RestTemplate restTemplate = new RestTemplate();
		server = MockRestServiceServer.createServer(restTemplate);
		service.setRestOperations(restTemplate);
	}

	@Test
	void createsTheUserOnTheFirstLogin() {
		OAuth2User user = login("""
				{"id": "80351110224678912", "username": "nelly", "global_name": "Nelly", "avatar": "a_8342729096ea"}
				""");

		assertThat(user.getName()).isEqualTo(DISCORD_ID);
		assertThat(repository.findByDiscordId(DISCORD_ID)).hasValueSatisfying((saved) -> {
			assertThat(saved.getId()).isPositive();
			assertThat(saved.getName()).isEqualTo("Nelly");
			assertThat(saved.getAvatarUrl())
				.isEqualTo("https://cdn.discordapp.com/avatars/80351110224678912/a_8342729096ea.png");
		});
	}

	@Test
	void updatesTheNameAndTheAvatarOnTheNextLogins() {
		login("""
				{"id": "80351110224678912", "username": "nelly", "global_name": "Nelly", "avatar": "old"}
				""");
		login("""
				{"id": "80351110224678912", "username": "nelly", "global_name": "Nelly B.", "avatar": null}
				""");

		assertThat(repository.findByDiscordId(DISCORD_ID)).hasValueSatisfying((saved) -> {
			assertThat(saved.getName()).isEqualTo("Nelly B.");
			assertThat(saved.getAvatarUrl()).isNull();
		});
	}

	@Test
	void usesTheUsernameWithoutADisplayName() {
		login("""
				{"id": "80351110224678912", "username": "nelly", "global_name": null, "avatar": null}
				""");

		assertThat(repository.findByDiscordId(DISCORD_ID)).map(AppUser::getName).contains("nelly");
	}

	@ParameterizedTest
	@MethodSource
	void rejectsTheLoginWhenTheUserCannotBeSaved(RuntimeException failure) {
		willThrow(failure).given(repository).insertOrUpdate(any(), any(), any());

		assertThatExceptionOfType(InternalAuthenticationServiceException.class).isThrownBy(() -> login("""
				{"id": "80351110224678912", "username": "nelly", "global_name": "Nelly", "avatar": null}
				""")).withCause(failure);
	}

	private static Stream<RuntimeException> rejectsTheLoginWhenTheUserCannotBeSaved() {
		return Stream.of(new DataAccessResourceFailureException("connection lost"),
				new CannotCreateTransactionException("database is down"));
	}

	private OAuth2User login(String discordUser) {
		server.reset();
		server.expect(requestTo(USER_URL))
			.andExpect(header("Authorization", "Bearer test-token"))
			.andRespond(withSuccess(discordUser, MediaType.APPLICATION_JSON));
		return service.loadUser(new OAuth2UserRequest(discordRegistration(),
				new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "test-token", null, null)));
	}

	private static ClientRegistration discordRegistration() {
		return ClientRegistration.withRegistrationId("discord")
			.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
			.clientId("client-id")
			.redirectUri("https://linkup.test/callback")
			.authorizationUri("https://discord.com/oauth2/authorize")
			.tokenUri("https://discord.com/api/oauth2/token")
			.userInfoUri(USER_URL)
			.userNameAttributeName("id")
			.build();
	}

}
