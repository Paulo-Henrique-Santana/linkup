package com.linkup.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.linkup.TestcontainersConfiguration;
import com.linkup.user.AppUser;
import com.linkup.user.UserService;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, EventService.class, EventMapperImpl.class })
class EventServiceTests {

	private static final LocalDate DATE = LocalDate.of(2026, 12, 31);

	@Autowired
	private EventService service;

	@Autowired
	private JdbcClient jdbcClient;

	@Autowired
	private TestEntityManager entityManager;

	@MockitoBean
	private UserService userService;

	@Test
	void savesTheEventOpenForVotingWithItsCreator() {
		long creatorId = insertUser();
		given(userService.findUser("discord", "80351110224678912"))
			.willReturn(Optional.of(entityManager.find(AppUser.class, creatorId)));

		CreatedEvent event = service.create("discord", "80351110224678912", new NewEvent(DATE)).orElseThrow();

		assertThat(event).isEqualTo(new CreatedEvent(event.id(), DATE, EventStatus.VOTING));
		assertThat(jdbcClient.sql("select id, date::text, status, creator_id from event").query().listOfRows())
			.containsExactly(Map.of("id", event.id(), "date", "2026-12-31", "status", "VOTING", "creator_id", creatorId));
	}

	@Test
	void savesNothingWhenTheUserNoLongerExists() {
		given(userService.findUser("discord", "80351110224678912")).willReturn(Optional.empty());

		assertThat(service.create("discord", "80351110224678912", new NewEvent(DATE))).isEmpty();
		assertThat(jdbcClient.sql("select id from event").query().listOfRows()).isEmpty();
	}

	private long insertUser() {
		return jdbcClient.sql("""
				insert into app_user (provider, provider_user_id, name)
				values ('discord', '80351110224678912', 'Nelly')
				returning id
				""").query(Long.class).single();
	}

}
