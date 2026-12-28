package com.linkup.catalog.tmdb;

import com.linkup.catalog.CatalogDetails;
import com.linkup.catalog.CatalogItem;
import com.linkup.catalog.CatalogItemKind;
import com.linkup.catalog.CatalogSeriesStatus;
import com.linkup.catalog.CatalogSource;
import com.linkup.catalog.CatalogWatchDetails;
import com.linkup.catalog.tmdb.TmdbDetailsResponse.Genre;
import com.linkup.catalog.tmdb.TmdbDetailsResponse.Translations;
import com.linkup.catalog.tmdb.TmdbDetailsResponse.Video;
import com.linkup.catalog.tmdb.TmdbDetailsResponse.Videos;
import com.linkup.catalog.tmdb.TmdbSearchResponse.Result;
import com.linkup.event.EventType;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
class TmdbClient implements CatalogSource {

	private static final String MOVIE = "movie";

	private static final String TV = "tv";

	private static final String IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w185";

	private static final String TRAILER_BASE_URL = "https://www.youtube.com/watch?v=";

	private static final Comparator<Video> BEST_TRAILER = Comparator
		.comparing((Video video) -> !"pt".equals(video.language()))
		.thenComparing((video) -> !Boolean.TRUE.equals(video.official()))
		.thenComparing(Video::publishedAt, Comparator.nullsLast(Comparator.naturalOrder()));

	private static final Map<Long, String> GENRES_WITHOUT_TRANSLATION = Map.of(10759L, "Ação e aventura", 10762L,
			"Infantil", 10763L, "Notícias", 10764L, "Reality show", 10765L, "Ficção científica e fantasia", 10766L,
			"Novela", 10767L, "Talk show", 10768L, "Guerra e política");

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

	@Override
	public Optional<CatalogDetails> findDetails(CatalogItemKind kind, long externalId) {
		try {
			TmdbDetailsResponse response = restClient.get()
				.uri("/{type}/{id}?language=pt-BR&append_to_response=videos,translations&include_video_language=pt-BR,en-US",
						kind == CatalogItemKind.MOVIE ? MOVIE : TV, externalId)
				.retrieve()
				.body(TmdbDetailsResponse.class);
			return Optional.ofNullable(response).map((details) -> toDetails(kind, details));
		}
		catch (HttpClientErrorException.NotFound exception) {
			return Optional.empty();
		}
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
		String fallbackOverview = hasOverview(result) ? null : fallbackOverviews.get(key(result));
		return new CatalogItem(movie ? CatalogItemKind.MOVIE : CatalogItemKind.SERIES, result.id(),
				movie ? result.title() : result.name(),
				releaseYear(movie ? result.releaseDate() : result.firstAirDate()),
				hasOverview(result) ? result.overview() : fallbackOverview, fallbackOverview != null,
				imageUrl(result.posterPath()));
	}

	private static CatalogDetails toDetails(CatalogItemKind kind, TmdbDetailsResponse response) {
		boolean movie = kind == CatalogItemKind.MOVIE;
		Integer ratingCount = positiveOrNull(response.voteCount());
		return new CatalogWatchDetails(movie ? response.title() : response.name(),
				releaseYear(movie ? response.releaseDate() : response.firstAirDate()), imageUrl(response.posterPath()),
				StringUtils.hasText(response.overview()) ? null : englishOverview(response.translations()),
				ratingCount == null ? null : response.voteAverage(), ratingCount == null ? 0 : ratingCount,
				genres(response.genres()), positiveOrNull(response.runtime()),
				positiveOrNull(response.numberOfSeasons()), positiveOrNull(response.numberOfEpisodes()),
				movie ? null : seriesStatus(response.status()), trailerUrl(response.videos()));
	}

	private static Integer releaseYear(LocalDate date) {
		return date == null ? null : date.getYear();
	}

	private static String imageUrl(String posterPath) {
		return posterPath == null ? null : IMAGE_BASE_URL + posterPath;
	}

	private static String englishOverview(Translations translations) {
		if (translations == null || translations.translations() == null) {
			return null;
		}
		return translations.translations()
			.stream()
			.filter((translation) -> "en".equals(translation.language()) && "US".equals(translation.country()))
			.map((translation) -> translation.data().overview())
			.filter(StringUtils::hasText)
			.findFirst()
			.orElse(null);
	}

	private static List<String> genres(List<Genre> genres) {
		return genres == null ? List.of()
				: genres.stream()
					.map((genre) -> GENRES_WITHOUT_TRANSLATION.getOrDefault(genre.id(), genre.name()))
					.toList();
	}

	private static CatalogSeriesStatus seriesStatus(String status) {
		return switch (status) {
			case "Planned" -> CatalogSeriesStatus.PLANNED;
			case "In Production" -> CatalogSeriesStatus.IN_PRODUCTION;
			case "Returning Series" -> CatalogSeriesStatus.AIRING;
			case "Ended" -> CatalogSeriesStatus.ENDED;
			case "Canceled" -> CatalogSeriesStatus.CANCELED;
			case null, default -> null;
		};
	}

	private static String trailerUrl(Videos videos) {
		if (videos == null || videos.results() == null) {
			return null;
		}
		return videos.results()
			.stream()
			.filter((video) -> "YouTube".equals(video.site()) && "Trailer".equals(video.type()))
			.min(BEST_TRAILER)
			.map((video) -> TRAILER_BASE_URL + video.key())
			.orElse(null);
	}

	private static Integer positiveOrNull(Integer value) {
		return value == null || value <= 0 ? null : value;
	}

	private static boolean hasOverview(Result result) {
		return StringUtils.hasText(result.overview());
	}

	private static String key(Result result) {
		return result.mediaType() + result.id();
	}

}
