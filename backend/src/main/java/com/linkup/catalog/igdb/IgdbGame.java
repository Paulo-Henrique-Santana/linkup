package com.linkup.catalog.igdb;

import java.time.Instant;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

@JsonNaming(SnakeCaseStrategy.class)
record IgdbGame(long id, String name, Cover cover, Instant firstReleaseDate, String summary, Integer totalRatingCount) {

	int popularity() {
		return totalRatingCount == null ? 0 : totalRatingCount;
	}

	@JsonNaming(SnakeCaseStrategy.class)
	record Cover(String imageId) {
	}

}
