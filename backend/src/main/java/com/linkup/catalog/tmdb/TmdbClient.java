package com.linkup.catalog.tmdb;

import com.linkup.catalog.CatalogItem;
import com.linkup.catalog.CatalogItemKind;
import com.linkup.catalog.CatalogSource;
import com.linkup.catalog.tmdb.TmdbSearchResponse.Result;
import com.linkup.event.EventType;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
class TmdbClient implements CatalogSource {

	private static final String MOVIE = "movie";

	private static final String TV = "tv";

	private static final String IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w185";

	private final TmdbProperties properties;

	private final RestClient restClient;

	TmdbClient(TmdbProperties properties, RestClient.Builder restClientBuilder) {
		this.properties = properties;
		this.restClient = restClientBuilder.baseUrl("https://api.themoviedb.org/3")
			.defaultHeaders((headers) -> headers.setBearerAuth(properties.accessToken()))
			.build();
	}

	@Override
	public EventType eventType() {
		return EventType.WATCH;
	}

	@Override
	public boolean isConfigured() {
		return StringUtils.hasText(properties.accessToken());
	}

	@Override
	public List<CatalogItem> search(String query) {
		List<Result> results = request(query, "pt-BR");
		Map<String, String> fallbackOverviews = results.stream().allMatch(TmdbClient::hasOverview) ? Map.of()
				: englishOverviews(query);
		return results.stream().map((result) -> toItem(result, fallbackOverviews)).toList();
	}

	private Map<String, String> englishOverviews(String query) {
		try {
			return request(query, "en-US").stream()
				.filter(TmdbClient::hasOverview)
				.collect(Collectors.toMap(TmdbClient::key, Result::overview, (first, second) -> first));
		}
		catch (RestClientException exception) {
			log.warn("Could not load the English overviews from TMDB", exception);
			return Map.of();
		}
	}

	private List<Result> request(String query, String language) {
		TmdbSearchResponse response = restClient.get()
			.uri("/search/multi?query={query}&language={language}&include_adult=false", query, language)
			.retrieve()
			.body(TmdbSearchResponse.class);
		if (response == null || response.results() == null) {
			return List.of();
		}
		return response.results().stream().filter((result) -> Set.of(MOVIE, TV).contains(result.mediaType())).toList();
	}

	private static CatalogItem toItem(Result result, Map<String, String> fallbackOverviews) {
		boolean movie = MOVIE.equals(result.mediaType());
		LocalDate date = movie ? result.releaseDate() : result.firstAirDate();
		return new CatalogItem(movie ? CatalogItemKind.MOVIE : CatalogItemKind.SERIES, result.id(),
				movie ? result.title() : result.name(), date == null ? null : date.getYear(),
				hasOverview(result) ? result.overview() : fallbackOverviews.get(key(result)),
				result.posterPath() == null ? null : IMAGE_BASE_URL + result.posterPath());
	}

	private static boolean hasOverview(Result result) {
		return StringUtils.hasText(result.overview());
	}

	private static String key(Result result) {
		return result.mediaType() + result.id();
	}

}
