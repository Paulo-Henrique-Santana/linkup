package com.linkup.event;

import com.linkup.catalog.CatalogDetails;
import com.linkup.catalog.CatalogItemKind;
import com.linkup.user.AppUser;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class SuggestedItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Event event;

	@Enumerated(EnumType.STRING)
	private CatalogItemKind kind;

	private long externalId;

	private String title;

	private Integer releaseYear;

	private String imageUrl;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private AppUser suggestedBy;

	SuggestedItem(Event event, CatalogItemKind kind, long externalId, CatalogDetails details, AppUser suggestedBy) {
		this.event = event;
		this.kind = kind;
		this.externalId = externalId;
		this.title = details.title();
		this.releaseYear = details.releaseYear();
		this.imageUrl = details.imageUrl();
		this.suggestedBy = suggestedBy;
	}

}
