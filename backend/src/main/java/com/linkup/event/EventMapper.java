package com.linkup.event;

import com.linkup.event.EventDetails.EventItem;
import com.linkup.event.EventDetails.EventParticipant;
import com.linkup.event.EventDetails.EventTime;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface EventMapper {

	CreatedEvent toCreatedEvent(Event event);

	EventDetails toEventDetails(Event event, boolean createdByCurrentUser);

	@Mapping(target = "name", source = "user.name")
	@Mapping(target = "avatarUrl", source = "user.avatarUrl")
	EventParticipant toEventParticipant(Participant participant);

	@Mapping(target = "suggestedBy", source = "suggestedBy.name")
	EventItem toEventItem(SuggestedItem item);

	@Mapping(target = "suggestedBy", source = "suggestedBy.name")
	EventTime toEventTime(SuggestedTime time);

}
