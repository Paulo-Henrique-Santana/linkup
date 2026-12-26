package com.linkup.catalog.igdb;

import com.linkup.catalog.CatalogDetails;
import com.linkup.catalog.CatalogItem;
import com.linkup.catalog.CatalogItemKind;
import com.linkup.catalog.CatalogSource;
import com.linkup.event.EventType;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
class IgdbClient implements CatalogSource {

	private static final MediaType PLAIN_TEXT = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

	private static final int MAX_RESULTS = 20;

	private static final int WHOLE_WORDS_RESULTS = 10;

	private static final Comparator<IgdbGame> MOST_POPULAR = Comparator.comparing(IgdbGame::popularity).reversed();

	private static final String WHOLE_WORDS_QUERY = """
			search "%s";
			fields name,cover.image_id,first_release_date,summary,total_rating_count;
			where version_parent = null & game_type = (0,4,8,9,10,11);
			limit 50;
			""";

	private static final String WORD_START_QUERY = """
			fields name,cover.image_id,first_release_date,summary,total_rating_count;
			where version_parent = null & game_type = (0,4,8,9,10,11)
				& (slug ~ "%1$s"* | slug ~ *"-%1$s"* | name ~ "%2$s"* | name ~ *" %2$s"*);
			sort total_rating_count desc;
			limit 20;
			""";

	private static final String DETAILS_QUERY = """
			fields summary,total_rating,total_rating_count,genres.name,themes.name,game_modes.name,
				multiplayer_modes.onlinemax,multiplayer_modes.onlinecoopmax,
				language_supports.language.locale,language_supports.language_support_type,
				videos.name,videos.video_id,websites.type,websites.url;
			where id = %d;
			""";

	private static final ParameterizedTypeReference<List<IgdbGame>> GAMES = new ParameterizedTypeReference<>() {
	};

	private static final ParameterizedTypeReference<List<IgdbGameDetails>> GAMES_DETAILS = new ParameterizedTypeReference<>() {
	};

	private static final String IMAGE_URL = "https://images.igdb.com/igdb/image/upload/t_cover_small_2x/%s.jpg";

	private final IgdbProperties properties;

	private final TwitchTokenProvider tokenProvider;

	private final IgdbRequestLimiter limiter = new IgdbRequestLimiter(8, Duration.ofMillis(260), Duration.ofSeconds(2));

	private final RestClient restClient;

	IgdbClient(IgdbProperties properties, RestClient.Builder restClientBuilder) {
		this.properties = properties;
		this.tokenProvider = new TwitchTokenProvider(properties, restClientBuilder.clone(), InstantSource.system());
		this.restClient = restClientBuilder.clone()
			.baseUrl("https://api.igdb.com/v4")
			.defaultHeader("Client-ID", properties.clientId())
			.build();
	}

	@Override
	public EventType eventType() {
		return EventType.PLAY;
	}

	@Override
	public boolean isConfigured() {
		return StringUtils.hasText(properties.clientId()) && StringUtils.hasText(properties.clientSecret());
	}

	@Override
	public List<CatalogItem> search(String query) {
		String term = query.replaceAll("[\"\\\\\\p{Cntrl}]", " ").strip();
		if (term.isEmpty()) {
			return List.of();
		}
		String slug = toSlug(term);
		List<IgdbGame> wholeWords = request(WHOLE_WORDS_QUERY.formatted(term), GAMES);
		List<IgdbGame> wordStarts = slug.isEmpty() ? List.of()
				: request(WORD_START_QUERY.formatted(slug, term), GAMES);
		return merge(slug, wholeWords, wordStarts).map(IgdbClient::toItem).toList();
	}

	@Override
	public Optional<CatalogDetails> findDetails(CatalogItemKind kind, long externalId) {
		return request(DETAILS_QUERY.formatted(externalId), GAMES_DETAILS).stream()
			.findFirst()
			.map(IgdbDetailsMapper::toDetails);
	}

	private static Stream<IgdbGame> merge(String slug, List<IgdbGame> wholeWords, List<IgdbGame> wordStarts) {
		IgdbGame sameTitle = Stream.concat(wholeWords.stream(), wordStarts.stream())
			.filter((game) -> toSlug(game.name()).equals(slug))
			.min(MOST_POPULAR)
			.orElse(null);
		Set<Long> ids = new HashSet<>();
		return Stream
			.of(Stream.ofNullable(sameTitle), wholeWords.stream().sorted(MOST_POPULAR).limit(WHOLE_WORDS_RESULTS),
					wordStarts.stream(), wholeWords.stream().sorted(MOST_POPULAR))
			.flatMap(Function.identity())
			.filter((game) -> ids.add(game.id()))
			.limit(MAX_RESULTS)
			.sorted(Comparator.comparing((IgdbGame game) -> game != sameTitle).thenComparing(MOST_POPULAR));
	}

	private <T> List<T> request(String body, ParameterizedTypeReference<List<T>> type) {
		String token = tokenProvider.token();
		try {
			return request(body, type, token);
		}
		catch (HttpClientErrorException.Unauthorized exception) {
			return request(body, type, tokenProvider.tokenOtherThan(token));
		}
	}

	private <T> List<T> request(String body, ParameterizedTypeReference<List<T>> type, String token) {
		List<T> games = limiter.execute(() -> restClient.post()
			.uri("/games")
			.headers((headers) -> headers.setBearerAuth(token))
			.contentType(PLAIN_TEXT)
			.accept(MediaType.APPLICATION_JSON)
			.body(body)
			.retrieve()
			.body(type));
		return games == null ? List.of() : games;
	}

	private static String toSlug(String text) {
		return Normalizer.normalize(text, Normalizer.Form.NFD)
			.replaceAll("[\\p{M}'’´`]", "")
			.toLowerCase(Locale.ROOT)
			.replaceAll("[^\\p{L}\\p{N}]+", "-")
			.replaceAll("^-|-$", "");
	}

	private static CatalogItem toItem(IgdbGame game) {
		return new CatalogItem(CatalogItemKind.GAME, game.id(), game.name(),
				game.firstReleaseDate() == null ? null : game.firstReleaseDate().atZone(ZoneOffset.UTC).getYear(),
				game.summary(), StringUtils.hasText(game.summary()),
				game.cover() == null ? null : IMAGE_URL.formatted(game.cover().imageId()));
	}

}
