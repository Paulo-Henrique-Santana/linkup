package com.linkup.event;

import org.springframework.data.repository.Repository;

interface EventRepository extends Repository<Event, Long> {

	Event save(Event event);

}
