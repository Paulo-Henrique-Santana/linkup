package com.linkup.event;

import com.linkup.user.UserService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class EventService {

	private final EventRepository repository;

	private final UserService userService;

	private final EventMapper mapper;

	@Transactional
	Optional<CreatedEvent> create(String provider, String providerUserId, NewEvent newEvent) {
		return userService.findUser(provider, providerUserId)
			.map((creator) -> repository.save(new Event(newEvent.date(), creator)))
			.map(mapper::toCreatedEvent);
	}

}
