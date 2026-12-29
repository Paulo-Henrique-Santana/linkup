package com.linkup.event;

import java.time.LocalDate;
import java.util.UUID;

record CreatedEvent(long id, UUID inviteCode, LocalDate date, EventStatus status) {
}
