package com.linkup.event;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.ZoneOffset;

record NewEvent(@NotNull LocalDate date) {

	private static final ZoneOffset LAST_TIME_ZONE = ZoneOffset.ofHours(-12);

	@AssertTrue(message = "must not have passed in every time zone")
	boolean isDateNotPast() {
		return date == null || !date.isBefore(LocalDate.now(LAST_TIME_ZONE));
	}

}
