package com.linkup.event;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;
import org.hibernate.validator.constraints.UniqueElements;

record NewEvent(@NotNull LocalDate date, LocalTime suggestedTime,
		@UniqueElements List<@NotNull @Valid NewSuggestedItem> suggestedItems) {

	private static final ZoneOffset LAST_TIME_ZONE = ZoneOffset.ofHours(-12);

	private static final int MAX_ITEMS_PER_TYPE = 3;

	NewEvent {
		suggestedItems = suggestedItems == null ? List.of() : suggestedItems;
	}

	@AssertTrue(message = "must not have passed in every time zone")
	boolean isDateNotPast() {
		return date == null || !date.isBefore(LocalDate.now(LAST_TIME_ZONE));
	}

	@AssertTrue(message = "must have only hours and minutes")
	boolean isSuggestedTimeInMinutes() {
		return suggestedTime == null || suggestedTime.equals(suggestedTime.truncatedTo(ChronoUnit.MINUTES));
	}

	@AssertTrue(message = "must have at most " + MAX_ITEMS_PER_TYPE + " items to watch and "
			+ MAX_ITEMS_PER_TYPE + " to play")
	boolean isSuggestedItemsWithinLimit() {
		return suggestedItems.stream()
			.filter((item) -> item != null && item.kind() != null)
			.collect(Collectors.groupingBy((item) -> item.kind().getEventType(), Collectors.counting()))
			.values()
			.stream()
			.allMatch((count) -> count <= MAX_ITEMS_PER_TYPE);
	}

}
