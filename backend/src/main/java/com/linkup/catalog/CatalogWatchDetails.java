package com.linkup.catalog;

import java.util.List;

public record CatalogWatchDetails(String overviewToTranslate, Double rating, int ratingCount, List<String> genres,
		Integer runtimeMinutes, Integer seasonCount, Integer episodeCount, CatalogSeriesStatus seriesStatus,
		String trailerUrl) implements CatalogDetails {
}
