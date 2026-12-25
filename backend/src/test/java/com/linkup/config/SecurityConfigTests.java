package com.linkup.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

@ExtendWith(OutputCaptureExtension.class)
@WebMvcTest(SecurityConfig.class)
@TestPropertySource(properties = { "linkup.frontend-url=https://linkup.test",
		"spring.security.oauth2.client.registration.discord.client-id=client-id" })
class SecurityConfigTests {

	private static final String CALLBACK = "/api/login/oauth2/code/discord";

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenClient;

	@MockitoBean
	private OAuth2UserService<OAuth2UserRequest, OAuth2User> userService;

	private final MockHttpSession session = new MockHttpSession();

	@Test
	void startsTheLoginOnDiscord() {
		assertThat(startLogin()).hasScheme("https")
			.hasHost("discord.com")
			.hasPath("/oauth2/authorize")
			.hasParameter("response_type", "code")
			.hasParameter("client_id", "client-id")
			.hasParameter("scope", "identify")
			.hasParameter("prompt", "none")
			.hasParameter("redirect_uri", "http://localhost" + CALLBACK);
	}

	@Test
	void opensTheCreateEventScreenAfterTheLogin() {
		givenAnAccessToken();
		given(userService.loadUser(any()))
			.willReturn(new DefaultOAuth2User(AuthorityUtils.NO_AUTHORITIES, Map.of("id", "80351110224678912"), "id"));

		assertThat(finishLogin(Map.of("code", "code"))).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/events/new");
	}

	@Test
	void returnsToTheLoginScreenWhenTheLoginIsCancelled() {
		assertThat(finishLogin(Map.of("error", "access_denied"))).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/login?error");
	}

	@Test
	void returnsToTheLoginScreenWhenTheUserCannotBeSaved() {
		givenAnAccessToken();
		given(userService.loadUser(any())).willThrow(new InternalAuthenticationServiceException("database is down"));

		assertThat(finishLogin(Map.of("code", "code"))).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/login?error");
	}

	@Test
	void logsTheReasonOfAFailedLoginInASingleLine(CapturedOutput output) {
		finishLogin(Map.of("error", "server_error", "error_description", "first\r\nsecond"));

		assertThat(output).contains("The login with Discord failed: [server_error] first second");
	}

	private void givenAnAccessToken() {
		given(tokenClient.getTokenResponse(any())).willReturn(OAuth2AccessTokenResponse.withToken("token")
			.tokenType(OAuth2AccessToken.TokenType.BEARER)
			.expiresIn(60)
			.build());
	}

	private URI startLogin() {
		MvcTestResult result = mvc.get()
			.uri("/api/oauth2/authorization/discord")
			.contextPath("/api")
			.session(session)
			.exchange();
		assertThat(result).hasStatus3xxRedirection();
		return URI.create(result.getResponse().getRedirectedUrl());
	}

	private MvcTestResult finishLogin(Map<String, String> parameters) {
		String state = UriComponentsBuilder.fromUri(startLogin()).build().getQueryParams().getFirst("state");
		var request = mvc.get()
			.uri(CALLBACK)
			.contextPath("/api")
			.session(session)
			.param("state", UriUtils.decode(state, StandardCharsets.UTF_8));
		parameters.forEach(request::param);
		return request.exchange();
	}

}
