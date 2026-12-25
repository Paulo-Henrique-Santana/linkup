package com.linkup.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import com.linkup.config.SecurityConfig;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@Import(SecurityConfig.class)
@WebMvcTest(UserController.class)
class UserControllerTests {

	private static final String DISCORD_ID = "80351110224678912";

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private UserService userService;

	@Test
	@WithMockUser(DISCORD_ID)
	void returnsTheLoggedInUser() {
		given(userService.findCurrentUser(DISCORD_ID))
			.willReturn(Optional.of(new CurrentUser("Nelly", "https://avatar/nelly.png")));

		assertThat(mvc.get().uri("/users/me")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
				{
					"name": "Nelly",
					"avatarUrl": "https://avatar/nelly.png"
				}
				""");
	}

	@Test
	@WithMockUser(DISCORD_ID)
	void asksForANewLoginWhenTheUserNoLongerExists() {
		given(userService.findCurrentUser(DISCORD_ID)).willReturn(Optional.empty());

		assertThat(mvc.get().uri("/users/me")).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void requiresTheLogin() {
		assertThat(mvc.get().uri("/users/me")).hasStatus(HttpStatus.UNAUTHORIZED);
		verifyNoInteractions(userService);
	}

}
