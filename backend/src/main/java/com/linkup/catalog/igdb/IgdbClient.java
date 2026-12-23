package com.linkup.catalog.igdb;

import com.linkup.catalog.CatalogItem;
import com.linkup.catalog.CatalogItemKind;
import com.linkup.catalog.CatalogSource;
import com.linkup.event.EventType;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
class IgdbClient implements CatalogSource {

	private static final MediaType PLAIN_TEXT = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

	private static final String QUERY = """
			search "%s";
			fields name,cover.image_id,first_release_date,summary;
			where version_parent = null & game_type = (0,4,8,9,10,11);
			limit 20;
			""";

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
		String body = QUERY.formatted(term);
		String token = tokenProvider.token();
		try {
			return request(body, token);
		}
		catch (HttpClientErrorException.Unauthorized exception) {
			return request(body, tokenProvider.tokenOtherThan(token));
		}
	}

	private List<CatalogItem> request(String body, String token) {
		List<IgdbGame> games = limiter.execute(() -> restClient.post()
			.uri("/games")
			.headers((headers) -> headers.setBearerAuth(token))
			.contentType(PLAIN_TEXT)
			.accept(MediaType.APPLICATION_JSON)
			.body(body)
			.retrieve()
			.body(new ParameterizedTypeReference<>() {
			}));
		return games == null ? List.of() : games.stream().map(IgdbClient::toItem).toList();
	}

	private static CatalogItem toItem(IgdbGame game) {
		return new CatalogItem(CatalogItemKind.GAME, game.id(), game.name(),
				game.firstReleaseDate() == null ? null : game.firstReleaseDate().atZone(ZoneOffset.UTC).getYear(),
				game.summary(), game.cover() == null ? null : IMAGE_URL.formatted(game.cover().imageId()));
	}

}
