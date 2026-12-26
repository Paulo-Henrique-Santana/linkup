package com.linkup.catalog;

public sealed interface CatalogDetails permits CatalogWatchDetails, CatalogGameDetails {

	String overviewToTranslate();

}
