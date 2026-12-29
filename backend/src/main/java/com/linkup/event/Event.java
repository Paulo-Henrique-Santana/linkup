package com.linkup.event;

import com.linkup.catalog.CatalogDetails;
import com.linkup.catalog.CatalogItemKind;
import com.linkup.user.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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

	private UUID inviteCode;

	private LocalDate date;

	@Enumerated(EnumType.STRING)
	private EventStatus status;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private AppUser creator;

	@OrderBy("id")
	@OneToMany(mappedBy = "event", cascade = CascadeType.PERSIST)
	private List<Participant> participants = new ArrayList<>();

	@OrderBy("id")
	@OneToMany(mappedBy = "event", cascade = CascadeType.PERSIST)
	private List<SuggestedItem> suggestedItems = new ArrayList<>();

	@OrderBy("time")
	@OneToMany(mappedBy = "event", cascade = CascadeType.PERSIST)
	private List<SuggestedTime> suggestedTimes = new ArrayList<>();

	Event(LocalDate date, AppUser creator) {
		this.inviteCode = UUID.randomUUID();
		this.date = date;
		this.status = EventStatus.VOTING;
		this.creator = creator;
		this.participants.add(new Participant(this, creator));
	}

	void suggestItem(CatalogItemKind kind, long externalId, CatalogDetails details, AppUser suggestedBy) {
		suggestedItems.add(new SuggestedItem(this, kind, externalId, details, suggestedBy));
	}

	void suggestTime(LocalTime time, AppUser suggestedBy) {
		suggestedTimes.add(new SuggestedTime(this, time, suggestedBy));
	}

}
