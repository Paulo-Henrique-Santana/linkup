package com.linkup.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;

import com.linkup.TestcontainersConfiguration;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.CannotCreateTransactionException;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, UserService.class, UserMapperImpl.class })
class UserServiceTests {

	@Autowired
	private UserService service;

	@MockitoSpyBean
	private AppUserRepository repository;

	@Test
	void findsTheUserByTheProviderAndItsId() {
		service.saveOnLogin("discord", "80351110224678912", "Nelly", "https://avatar/nelly.png");
		service.saveOnLogin("discord", "80351110224678913", "Phibi", null);

		assertThat(service.findCurrentUser("discord", "80351110224678912"))
			.contains(new CurrentUser("Nelly", "https://avatar/nelly.png"));
		assertThat(service.findCurrentUser("discord", "80351110224678913")).contains(new CurrentUser("Phibi", null));
	}

	@Test
	void keepsTheUsersOfEachProviderApart() {
		service.saveOnLogin("discord", "80351110224678912", "Nelly", null);
		service.saveOnLogin("google", "80351110224678912", "Phibi", null);

		assertThat(service.findCurrentUser("discord", "80351110224678912")).contains(new CurrentUser("Nelly", null));
		assertThat(service.findCurrentUser("google", "80351110224678912")).contains(new CurrentUser("Phibi", null));
	}

	@Test
	void findsNothingForAnUnknownId() {
		assertThat(service.findCurrentUser("discord", "80351110224678912")).isEmpty();
	}

	@ParameterizedTest
	@MethodSource
	void rejectsTheLoginWhenTheUserCannotBeSaved(RuntimeException failure) {
		willThrow(failure).given(repository).insertOrUpdate(any(), any(), any(), any());

		assertThatExceptionOfType(InternalAuthenticationServiceException.class)
			.isThrownBy(() -> service.saveOnLogin("discord", "80351110224678912", "Nelly", null))
			.withCause(failure);
	}

	private static Stream<RuntimeException> rejectsTheLoginWhenTheUserCannotBeSaved() {
		return Stream.of(new DataAccessResourceFailureException("connection lost"),
				new CannotCreateTransactionException("database is down"));
	}

}
