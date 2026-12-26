package com.linkup.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import com.linkup.config.SecurityConfig;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@Import(SecurityConfig.class)
@WebMvcTest(UserController.class)
class UserControllerTests {

	private static final String GOOGLE_ID = "110169484474386276334";

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private UserService userService;

	@Test
	void returnsTheLoggedInUser() {
		given(userService.findCurrentUser("google", GOOGLE_ID))
			.willReturn(Optional.of(new CurrentUser("Nelly", "https://avatar/nelly.png")));

		assertThat(mvc.get().uri("/users/me").with(googleLogin())).hasStatusOk().bodyJson().isStrictlyEqualTo("""
				{
					"name": "Nelly",
					"avatarUrl": "https://avatar/nelly.png"
				}
				""");
	}

	@Test
	void asksForANewLoginWhenTheUserNoLongerExists() {
		given(userService.findCurrentUser("google", GOOGLE_ID)).willReturn(Optional.empty());

		assertThat(mvc.get().uri("/users/me").with(googleLogin())).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void requiresTheLogin() {
		assertThat(mvc.get().uri("/users/me")).hasStatus(HttpStatus.UNAUTHORIZED);
		verifyNoInteractions(userService);
	}

	private static RequestPostProcessor googleLogin() {
		OAuth2User user = new DefaultOAuth2User(AuthorityUtils.NO_AUTHORITIES, Map.of("sub", GOOGLE_ID), "sub");
		return authentication(new OAuth2AuthenticationToken(user, user.getAuthorities(), "google"));
	}

}
