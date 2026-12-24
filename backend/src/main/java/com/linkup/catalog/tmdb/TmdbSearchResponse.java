package com.linkup.catalog.tmdb;

import java.time.LocalDate;
import java.util.List;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

record TmdbSearchResponse(List<Result> results) {

	@JsonNaming(SnakeCaseStrategy.class)
	record Result(long id, String mediaType, String title, String name, String overview, String posterPath,
			LocalDate releaseDate, LocalDate firstAirDate) {
	}

}
