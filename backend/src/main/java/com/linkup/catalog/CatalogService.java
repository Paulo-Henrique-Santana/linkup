package com.linkup.catalog;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.linkup.event.EventType;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class CatalogService {

	private final Map<EventType, CatalogSource> sources;

	private final Cache<SearchKey, List<CatalogItem>> searches = Caffeine.newBuilder()
		.maximumSize(500)
		.expireAfterWrite(Duration.ofHours(1))
		.build();

	CatalogService(List<CatalogSource> sources) {
		this.sources = sources.stream().collect(Collectors.toMap(CatalogSource::eventType, Function.identity()));
	}

	public List<CatalogItem> search(EventType type, String query) {
		CatalogSource source = sources.get(type);
		if (!source.isConfigured()) {
			throw new CatalogUnavailableException("Missing API credentials for the " + type + " catalog");
		}
		SearchKey key = new SearchKey(type, query.strip().toLowerCase(Locale.ROOT));
		try {
			return searches.get(key, (missing) -> source.search(missing.query()));
		}
		catch (RestClientException exception) {
			throw new CatalogUnavailableException("The " + type + " catalog request failed", exception);
		}
	}

	private record SearchKey(EventType type, String query) {
	}

}
