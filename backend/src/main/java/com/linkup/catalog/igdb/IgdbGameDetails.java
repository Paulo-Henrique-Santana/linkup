package com.linkup.catalog.igdb;

import java.time.Instant;
import java.util.List;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

@JsonNaming(SnakeCaseStrategy.class)
record IgdbGameDetails(String name, IgdbGame.Cover cover, Instant firstReleaseDate, String summary, Double totalRating,
		Integer totalRatingCount, List<Label> genres, List<Label> themes, List<Label> gameModes,
		List<MultiplayerMode> multiplayerModes, List<LanguageSupport> languageSupports, List<Video> videos,
		List<Website> websites) {

	record Label(long id, String name) {
	}

	record MultiplayerMode(Integer onlinemax, Integer onlinecoopmax) {
	}

	@JsonNaming(SnakeCaseStrategy.class)
	record LanguageSupport(Language language, Integer languageSupportType) {
	}

	record Language(String locale) {
	}

	@JsonNaming(SnakeCaseStrategy.class)
	record Video(long id, String name, String videoId) {
	}

	record Website(Integer type, String url) {
	}

}
