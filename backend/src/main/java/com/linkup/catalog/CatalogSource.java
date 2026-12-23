package com.linkup.catalog;

import com.linkup.event.EventType;
import java.util.List;

public interface CatalogSource {

	EventType eventType();

	boolean isConfigured();

	List<CatalogItem> search(String query);

}
