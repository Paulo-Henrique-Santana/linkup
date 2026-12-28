package com.linkup.event;

import com.linkup.user.AppUser;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class SuggestedTime {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Event event;

	private LocalTime time;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private AppUser suggestedBy;

	SuggestedTime(Event event, LocalTime time, AppUser suggestedBy) {
		this.event = event;
		this.time = time;
		this.suggestedBy = suggestedBy;
	}

}
