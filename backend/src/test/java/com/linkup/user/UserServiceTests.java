package com.linkup.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.linkup.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, UserService.class, UserMapperImpl.class })
class UserServiceTests {

	@Autowired
	private UserService service;

	@Autowired
	private AppUserRepository repository;

	@Test
	void findsTheUserByTheDiscordId() {
		repository.insertOrUpdate("80351110224678912", "Nelly", "https://avatar/nelly.png");
		repository.insertOrUpdate("80351110224678913", "Phibi", null);

		assertThat(service.findCurrentUser("80351110224678912"))
			.contains(new CurrentUser("Nelly", "https://avatar/nelly.png"));
		assertThat(service.findCurrentUser("80351110224678913")).contains(new CurrentUser("Phibi", null));
	}

	@Test
	void findsNothingForAnUnknownDiscordId() {
		assertThat(service.findCurrentUser("80351110224678912")).isEmpty();
	}

}
