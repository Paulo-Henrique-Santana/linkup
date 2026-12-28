package com.linkup.catalog;

public sealed interface CatalogDetails permits CatalogWatchDetails, CatalogGameDetails {

	String title();

	Integer releaseYear();

	String imageUrl();

	String overviewToTranslate();

}
