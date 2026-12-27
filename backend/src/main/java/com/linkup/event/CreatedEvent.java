package com.linkup.event;

import java.time.LocalDate;

record CreatedEvent(long id, LocalDate date, EventStatus status) {
}
