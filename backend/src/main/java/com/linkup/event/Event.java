package com.linkup.event;

import com.linkup.user.AppUser;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class Event {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private LocalDate date;

	@Enumerated(EnumType.STRING)
	private EventStatus status;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private AppUser creator;

	Event(LocalDate date, AppUser creator) {
		this.date = date;
		this.status = EventStatus.VOTING;
		this.creator = creator;
	}

}
