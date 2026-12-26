package com.linkup.catalog;

import java.util.List;

public record CatalogGameDetails(String overviewToTranslate, Double rating, int ratingCount, List<String> genres,
		List<String> themes, List<String> gameModes, Integer maxOnlinePlayers,
		List<CatalogLanguageSupport> portugueseSupport, String trailerUrl,
		List<CatalogStoreLink> storeLinks) implements CatalogDetails {
}
