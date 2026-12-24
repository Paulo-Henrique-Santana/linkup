package com.linkup.catalog;

public record CatalogItem(CatalogItemKind kind, long externalId, String title, Integer releaseYear, String overview,
		String imageUrl) {
}
