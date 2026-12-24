package com.linkup.catalog;

import com.linkup.event.EventType;
import java.util.List;
import java.util.Optional;

public interface CatalogSource {

	EventType eventType();

	boolean isConfigured();

	List<CatalogItem> search(String query);

	default Optional<CatalogDetails> findDetails(CatalogItemKind kind, long externalId) {
		return Optional.empty();
	}

}
