package com.linkup.event;

import org.mapstruct.Mapper;

@Mapper
interface EventMapper {

	CreatedEvent toCreatedEvent(Event event);

}
