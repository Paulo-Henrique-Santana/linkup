package com.linkup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.user.OAuth2User;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class LinkupApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void replacesTheDefaultUserServiceOfTheLogin(
			@Autowired OAuth2UserService<OAuth2UserRequest, OAuth2User> userService) {
		assertThat(userService).isNotExactlyInstanceOf(DefaultOAuth2UserService.class);
	}

}
