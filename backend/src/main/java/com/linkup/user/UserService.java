package com.linkup.user;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class UserService {

	private final AppUserRepository repository;

	private final UserMapper mapper;

	Optional<CurrentUser> findCurrentUser(String discordId) {
		return repository.findByDiscordId(discordId).map(mapper::toCurrentUser);
	}

}
