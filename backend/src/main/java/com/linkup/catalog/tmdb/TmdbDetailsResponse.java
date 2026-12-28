package com.linkup.catalog.tmdb;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

@JsonNaming(SnakeCaseStrategy.class)
record TmdbDetailsResponse(String title, String name, String posterPath, LocalDate releaseDate, LocalDate firstAirDate,
		String overview, Double voteAverage, Integer voteCount, List<Genre> genres, Integer runtime,
		Integer numberOfSeasons, Integer numberOfEpisodes, String status, Videos videos, Translations translations) {

	record Genre(long id, String name) {
	}

	record Videos(List<Video> results) {
	}

	@JsonNaming(SnakeCaseStrategy.class)
	record Video(@JsonProperty("iso_639_1") String language, String site, String type, String key, Boolean official,
			Instant publishedAt) {
	}

	record Translations(List<Translation> translations) {
	}

	record Translation(@JsonProperty("iso_639_1") String language, @JsonProperty("iso_3166_1") String country,
			TranslatedData data) {
	}

	record TranslatedData(String overview) {
	}

}
