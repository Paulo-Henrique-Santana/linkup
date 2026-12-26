package com.linkup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.web.servlet.client.RestTestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class LinkupApplicationTests {

	private RestTestClient client;

	@BeforeEach
	void setUp(@LocalServerPort int port) {
		client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port + "/api").build();
	}

	@Test
	void contextLoads() {
	}

	@Test
	void replacesTheDefaultUserServicesOfTheLogin(
			@Autowired OAuth2UserService<OAuth2UserRequest, OAuth2User> discordUserService,
			@Autowired OAuth2UserService<OidcUserRequest, OidcUser> googleUserService) {
		assertThat(discordUserService).isNotExactlyInstanceOf(DefaultOAuth2UserService.class);
		assertThat(googleUserService).isNotExactlyInstanceOf(OidcUserService.class);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness" })
	void keepsTheHealthChecksPublic(String uri) {
		client.get().uri(uri).exchange().expectStatus().isOk();
	}

	@ParameterizedTest
	@ValueSource(strings = { "/users/me", "/actuator", "/swagger-ui.html", "/v3/api-docs", "/login", "/logout",
			"/error" })
	void requiresTheLoginForTheOtherRoutes(String uri) {
		client.get().uri(uri).exchange().expectStatus().isUnauthorized();
	}

	@Test
	void asksForTheLoginWhenThereIsNoSessionAndNoCsrfToken() {
		client.post().uri("/logout").exchange().expectStatus().isUnauthorized();
	}

}
