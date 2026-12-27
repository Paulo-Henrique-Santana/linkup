package com.linkup.user;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

@Service
@RequiredArgsConstructor
public class UserService {

	private final AppUserRepository repository;

	private final UserMapper mapper;

	public Optional<AppUser> findUser(String provider, String providerUserId) {
		return repository.findByProviderAndProviderUserId(provider, providerUserId);
	}

	Optional<CurrentUser> findCurrentUser(String provider, String providerUserId) {
		return findUser(provider, providerUserId).map(mapper::toCurrentUser);
	}

	void saveOnLogin(String provider, String providerUserId, String name, String avatarUrl) {
		try {
			repository.insertOrUpdate(provider, providerUserId, name, avatarUrl);
		}
		catch (DataAccessException | TransactionException exception) {
			throw new InternalAuthenticationServiceException("The user could not be saved", exception);
		}
	}

}
