package com.linkup.event;

import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
class EventController {

	private final EventService eventService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CreatedEvent create(@Valid @RequestBody NewEvent newEvent, OAuth2AuthenticationToken authentication) {
		return eventService
			.create(authentication.getAuthorizedClientRegistrationId(), authentication.getName(), newEvent)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
	}

	@PostMapping("/{inviteCode}/participants")
	EventDetails join(@PathVariable UUID inviteCode, OAuth2AuthenticationToken authentication) {
		return eventService
			.join(authentication.getAuthorizedClientRegistrationId(), authentication.getName(), inviteCode)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
	}

}
