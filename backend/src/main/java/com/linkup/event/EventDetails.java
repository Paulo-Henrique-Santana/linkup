package com.linkup.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.linkup.catalog.CatalogItemKind;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

record EventDetails(LocalDate date, boolean createdByCurrentUser, List<EventParticipant> participants,
		List<EventItem> suggestedItems, List<EventTime> suggestedTimes) {

	record EventParticipant(String name, String avatarUrl) {
	}

	record EventItem(CatalogItemKind kind, long externalId, String title, Integer releaseYear, String imageUrl,
			String suggestedBy) {
	}

	record EventTime(@JsonFormat(pattern = "HH:mm") LocalTime time, String suggestedBy) {
	}

}
