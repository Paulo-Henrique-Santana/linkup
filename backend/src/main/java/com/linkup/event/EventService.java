package com.linkup.event;

import com.linkup.catalog.CatalogDetails;
import com.linkup.catalog.CatalogService;
import com.linkup.user.AppUser;
import com.linkup.user.UserService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
class EventService {

	private final EventRepository repository;

	private final UserService userService;

	private final CatalogService catalogService;

	private final EventMapper mapper;

	Optional<CreatedEvent> create(String provider, String providerUserId, NewEvent newEvent) {
		return userService.findUser(provider, providerUserId)
			.map((creator) -> repository.save(toEvent(newEvent, creator)))
			.map(mapper::toCreatedEvent);
	}

	private Event toEvent(NewEvent newEvent, AppUser creator) {
		Event event = new Event(newEvent.date(), creator);
		newEvent.suggestedItems()
			.forEach((item) -> event.suggestItem(item.kind(), item.externalId(), findDetails(item), creator));
		if (newEvent.suggestedTime() != null) {
			event.suggestTime(newEvent.suggestedTime(), creator);
		}
		return event;
	}

	private CatalogDetails findDetails(NewSuggestedItem item) {
		return catalogService.findDetails(item.kind(), item.externalId())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"The suggested item is not in the catalog"));
	}

}
