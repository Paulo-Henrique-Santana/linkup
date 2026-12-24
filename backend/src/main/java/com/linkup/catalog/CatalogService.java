package com.linkup.catalog;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.linkup.event.EventType;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class CatalogService {

	private final Map<EventType, CatalogSource> sources;

	private final Cache<SearchKey, List<CatalogItem>> searches = newCache();

	private final Cache<DetailsKey, Optional<CatalogDetails>> details = newCache();

	CatalogService(List<CatalogSource> sources) {
		this.sources = sources.stream().collect(Collectors.toMap(CatalogSource::eventType, Function.identity()));
	}

	public List<CatalogItem> search(EventType type, String query) {
		SearchKey key = new SearchKey(type, query.strip().toLowerCase(Locale.ROOT));
		return request(type, (source) -> searches.get(key, (missing) -> source.search(missing.query())));
	}

	public Optional<CatalogDetails> findDetails(CatalogItemKind kind, long externalId) {
		DetailsKey key = new DetailsKey(kind, externalId);
		return request(kind.getEventType(),
				(source) -> details.get(key, (missing) -> source.findDetails(missing.kind(), missing.externalId())));
	}

	private <T> T request(EventType type, Function<CatalogSource, T> call) {
		CatalogSource source = sources.get(type);
		if (!source.isConfigured()) {
			throw new CatalogUnavailableException("Missing API credentials for the " + type + " catalog");
		}
		try {
			return call.apply(source);
		}
		catch (RestClientException exception) {
			throw new CatalogUnavailableException("The " + type + " catalog request failed", exception);
		}
	}

	private static <K, V> Cache<K, V> newCache() {
		return Caffeine.newBuilder().maximumSize(500).expireAfterWrite(Duration.ofHours(1)).build();
	}

	private record SearchKey(EventType type, String query) {
	}

	private record DetailsKey(CatalogItemKind kind, long externalId) {
	}

}
