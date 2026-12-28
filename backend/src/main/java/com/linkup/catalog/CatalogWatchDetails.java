package com.linkup.catalog;

import java.util.List;

public record CatalogWatchDetails(String title, Integer releaseYear, String imageUrl, String overviewToTranslate,
		Double rating, int ratingCount, List<String> genres, Integer runtimeMinutes, Integer seasonCount,
		Integer episodeCount, CatalogSeriesStatus seriesStatus, String trailerUrl) implements CatalogDetails {
}
