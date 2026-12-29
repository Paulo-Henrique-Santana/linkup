package com.linkup.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import jakarta.servlet.http.Cookie;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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
		"spring.security.oauth2.client.registration.discord.client-id=client-id",
		"spring.security.oauth2.client.registration.google.client-id=google-client-id" })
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
		assertThat(startLogin("discord")).hasScheme("https")
			.hasHost("discord.com")
			.hasPath("/oauth2/authorize")
			.hasParameter("response_type", "code")
			.hasParameter("client_id", "client-id")
			.hasParameter("scope", "identify")
			.hasParameter("prompt", "none")
			.hasParameter("redirect_uri", "http://localhost" + CALLBACK);
	}

	@Test
	void startsTheLoginOnGoogle() {
		assertThat(startLogin("google")).hasScheme("https")
			.hasHost("accounts.google.com")
			.hasPath("/o/oauth2/v2/auth")
			.hasParameter("response_type", "code")
			.hasParameter("client_id", "google-client-id")
			.hasParameter("scope", "openid profile email")
			.hasParameter("redirect_uri", "http://localhost/api/login/oauth2/code/google");
	}

	@Test
	void opensTheCreateEventScreenAfterTheLogin() {
		givenAUser();

		assertThat(finishLogin(Map.of("code", "code"))).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/events/new");
	}

	@Test
	void returnsToTheRequestedScreenAfterTheLogin() {
		givenAUser();

		assertThat(finishLogin(Map.of("code", "code"), "/events/3f0c?tab=a%20b")).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/events/3f0c?tab=a%20b");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "https://evil.test", "evil.test", ".evil.test", "@evil.test", ":80/events",
			"/events\r\nSet-Cookie: a=b", "/events new" })
	void ignoresAReturnUrlThatIsNotAPath(String returnUrl) {
		givenAUser();

		assertThat(finishLogin(Map.of("code", "code"), returnUrl)).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/events/new");
	}

	@Test
	void forgetsTheReturnUrlWhenAnotherLoginStarts() {
		givenAUser();
		startLogin("google", "/events/3f0c");

		assertThat(finishLogin(Map.of("code", "code"))).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/events/new");
	}

	@Test
	void keepsTheReturnUrlWhenAnAbandonedLoginFails() {
		givenAUser();
		String abandonedState = state(startLogin("discord", "/events/3f0c"));
		String currentState = state(startLogin("discord", "/events/3f0c"));

		assertThat(callBack(abandonedState, Map.of("code", "code"))).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/login?error&returnUrl=%2Fevents%2F3f0c");
		assertThat(callBack(currentState, Map.of("code", "code"))).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/events/3f0c");
	}

	@Test
	void keepsTheReturnUrlWhenTheLoginIsCancelled() {
		assertThat(finishLogin(Map.of("error", "access_denied"), "/events/3f0c?a=b&c=d")).hasStatus3xxRedirection()
			.hasRedirectedUrl("https://linkup.test/login?error&returnUrl=%2Fevents%2F3f0c%3Fa%3Db%26c%3Dd");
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
	void requiresTheLoginWithoutRedirectingOrCreatingASession() {
		MvcTestResult result = mvc.get().uri("/api/events").contextPath("/api").exchange();

		assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED).doesNotContainHeader(HttpHeaders.LOCATION);
		assertThat(result.getRequest().getSession(false)).isNull();
	}

	@Test
	void acceptsTheSessionOfTheLogin() {
		login();

		assertThat(mvc.get().uri("/api/events").contextPath("/api").session(session)).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void letsTheFrontendReadTheCsrfToken() {
		assertThat(mvc.get().uri("/api/events").contextPath("/api")).cookies()
			.hasPath("XSRF-TOKEN", "/")
			.isHttpOnly("XSRF-TOKEN", false);
	}

	@Test
	void endsTheSessionOnTheLogout() {
		Cookie csrfToken = login();

		assertThat(mvc.post()
			.uri("/api/logout")
			.contextPath("/api")
			.session(session)
			.cookie(csrfToken)
			.header("X-XSRF-TOKEN", csrfToken.getValue())).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(session.isInvalid()).isTrue();
	}

	@Test
	void keepsTheSessionOnALogoutWithoutTheCsrfToken() {
		Cookie csrfToken = login();

		assertThat(mvc.post().uri("/api/logout").contextPath("/api").session(session).cookie(csrfToken))
			.hasStatus(HttpStatus.FORBIDDEN);
		assertThat(session.isInvalid()).isFalse();
	}

	@Test
	void logsTheReasonOfAFailedLoginInASingleLine(CapturedOutput output) {
		finishLogin(Map.of("error", "server_error", "error_description", "first\r\nsecond"));

		assertThat(output).contains("The login at " + CALLBACK + " failed: [server_error] first second");
	}

	private void givenAUser() {
		givenAnAccessToken();
		given(userService.loadUser(any()))
			.willReturn(new DefaultOAuth2User(AuthorityUtils.NO_AUTHORITIES, Map.of("id", "80351110224678912"), "id"));
	}

	private void givenAnAccessToken() {
		given(tokenClient.getTokenResponse(any())).willReturn(OAuth2AccessTokenResponse.withToken("token")
			.tokenType(OAuth2AccessToken.TokenType.BEARER)
			.expiresIn(60)
			.build());
	}

	private Cookie login() {
		givenAUser();
		return finishLogin(Map.of("code", "code")).getResponse().getCookie("XSRF-TOKEN");
	}

	private URI startLogin(String provider) {
		return startLogin(provider, null);
	}

	private URI startLogin(String provider, String returnUrl) {
		var request = mvc.get()
			.uri("/api/oauth2/authorization/" + provider)
			.contextPath("/api")
			.session(session);
		if (returnUrl != null) {
			request.param("returnUrl", returnUrl);
		}
		MvcTestResult result = request.exchange();
		assertThat(result).hasStatus3xxRedirection();
		return URI.create(result.getResponse().getRedirectedUrl());
	}

	private MvcTestResult finishLogin(Map<String, String> parameters) {
		return finishLogin(parameters, null);
	}

	private MvcTestResult finishLogin(Map<String, String> parameters, String returnUrl) {
		return callBack(state(startLogin("discord", returnUrl)), parameters);
	}

	private static String state(URI authorizationUri) {
		String state = UriComponentsBuilder.fromUri(authorizationUri).build().getQueryParams().getFirst("state");
		return UriUtils.decode(state, StandardCharsets.UTF_8);
	}

	private MvcTestResult callBack(String state, Map<String, String> parameters) {
		var request = mvc.get()
			.uri(CALLBACK)
			.contextPath("/api")
			.session(session)
			.param("state", state);
		parameters.forEach(request::param);
		return request.exchange();
	}

}
