package com.linkup.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class GoogleUserServiceTests {

	private static final String GOOGLE_ID = "110169484474386276334";

	private static final ClientRegistration GOOGLE = CommonOAuth2Provider.GOOGLE.getBuilder("google")
		.clientId("client-id")
		.build();

	private final UserService userService = mock();

	private final GoogleUserService service = new GoogleUserService(userService);

	private MockRestServiceServer server;

	@BeforeEach
	@SuppressWarnings("removal")
	void setUp() {
		RestTemplate restTemplate = new RestTemplate();
		server = MockRestServiceServer.createServer(restTemplate);
		DefaultOAuth2UserService userInfoService = new DefaultOAuth2UserService();
		userInfoService.setRestOperations(restTemplate);
		service.setOauth2UserService(userInfoService);
	}

	@Test
	void savesTheNameAndTheAvatarOfTheUser() {
		OidcUser user = login("""
				{"sub": "110169484474386276334", "name": "Nelly", "picture": "https://avatar/nelly.png"}
				""");

		assertThat(user.getName()).isEqualTo(GOOGLE_ID);
		verify(userService).saveOnLogin("google", GOOGLE_ID, "Nelly", "https://avatar/nelly.png");
	}

	@Test
	void savesAUserWithoutAnAvatar() {
		login("""
				{"sub": "110169484474386276334", "name": "Nelly"}
				""");

		verify(userService).saveOnLogin("google", GOOGLE_ID, "Nelly", null);
	}

	@Test
	void usesTheStartOfTheEmailWithoutAName() {
		login("""
				{"sub": "110169484474386276334", "email": "nelly@example.com"}
				""");

		verify(userService).saveOnLogin("google", GOOGLE_ID, "nelly", null);
	}

	private OidcUser login(String googleUser) {
		server.expect(requestTo(GOOGLE.getProviderDetails().getUserInfoEndpoint().getUri()))
			.andExpect(header("Authorization", "Bearer test-token"))
			.andRespond(withSuccess(googleUser, MediaType.APPLICATION_JSON));
		return service.loadUser(new OidcUserRequest(GOOGLE,
				new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "test-token", null, null),
				new OidcIdToken("id-token", null, null, Map.of("sub", GOOGLE_ID))));
	}

}
