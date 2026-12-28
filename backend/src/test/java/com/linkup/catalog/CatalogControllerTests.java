package com.linkup.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import com.linkup.config.SecurityConfig;
import com.linkup.event.EventType;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WithMockUser
@Import(SecurityConfig.class)
@WebMvcTest(CatalogController.class)
class CatalogControllerTests {

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private CatalogService catalogService;

	@MockitoBean
	private CatalogTranslationService translationService;

	@Test
	void returnsTheItemsFound() {
		given(catalogService.search(EventType.WATCH, "matrix")).willReturn(List.of(
				new CatalogItem(CatalogItemKind.MOVIE, 603, "Matrix", 1999, "Um hacker.", false,
						"https://image/matrix.jpg")));

		assertThat(mvc.get().uri("/catalog").param("type", "WATCH").param("query", "matrix")).hasStatusOk()
			.bodyJson()
			.isStrictlyEqualTo("""
					[{
						"kind": "MOVIE",
						"externalId": 603,
						"title": "Matrix",
						"releaseYear": 1999,
						"overview": "Um hacker.",
						"overviewInEnglish": false,
						"imageUrl": "https://image/matrix.jpg"
					}]
					""");
	}

	@Test
	void returnsTheDetailsOfASeries() {
		given(catalogService.findDetails(CatalogItemKind.SERIES, 1396))
			.willReturn(Optional.of(new CatalogWatchDetails("Breaking Bad", 2008, "https://image/poster",
					"A chemistry teacher.", 8.9, 19389, List.of("Drama", "Crime"), null, 5, 62, CatalogSeriesStatus.ENDED,
					"https://video/trailer")));

		assertThat(mvc.get().uri("/catalog/SERIES/1396")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
				{
					"title": "Breaking Bad",
					"releaseYear": 2008,
					"imageUrl": "https://image/poster",
					"overviewToTranslate": "A chemistry teacher.",
					"rating": 8.9,
					"ratingCount": 19389,
					"genres": ["Drama", "Crime"],
					"runtimeMinutes": null,
					"seasonCount": 5,
					"episodeCount": 62,
					"seriesStatus": "ENDED",
					"trailerUrl": "https://video/trailer"
				}
				""");
	}

	@Test
	void returnsTheDetailsOfAGame() {
		given(catalogService.findDetails(CatalogItemKind.GAME, 212089)).willReturn(Optional.of(new CatalogGameDetails(
				"Lethal Company", 2023, "https://image/cover", "A co-op horror.", 7.6, 225, List.of("Aventura"),
				List.of("Terror"), List.of("Cooperativo"), 4,
				List.of(CatalogLanguageSupport.SUBTITLES, CatalogLanguageSupport.INTERFACE), "https://video/trailer",
				List.of(new CatalogStoreLink(CatalogStore.STEAM, "https://store/game")))));

		assertThat(mvc.get().uri("/catalog/GAME/212089")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
				{
					"title": "Lethal Company",
					"releaseYear": 2023,
					"imageUrl": "https://image/cover",
					"overviewToTranslate": "A co-op horror.",
					"rating": 7.6,
					"ratingCount": 225,
					"genres": ["Aventura"],
					"themes": ["Terror"],
					"gameModes": ["Cooperativo"],
					"maxOnlinePlayers": 4,
					"portugueseSupport": ["SUBTITLES", "INTERFACE"],
					"trailerUrl": "https://video/trailer",
					"storeLinks": [{"store": "STEAM", "url": "https://store/game"}]
				}
				""");
	}

	@Test
	void reportsAnItemWithoutDetails() {
		given(catalogService.findDetails(CatalogItemKind.MOVIE, 1)).willReturn(Optional.empty());

		assertThat(mvc.get().uri("/catalog/MOVIE/1")).hasStatus(HttpStatus.NOT_FOUND)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
	}

	@ParameterizedTest
	@EnumSource
	void returnsTheTranslatedOverview(CatalogItemKind kind) {
		given(translationService.translateOverview(kind, 212089))
			.willReturn(Optional.of(new CatalogTranslatedOverview("Um terror cooperativo.")));

		assertThat(mvc.get().uri("/catalog/{kind}/212089/translated-overview", kind)).hasStatusOk()
			.bodyJson()
			.isStrictlyEqualTo("{\"overview\": \"Um terror cooperativo.\"}");
	}

	@Test
	void reportsAnItemWithoutAnOverviewToTranslate() {
		given(translationService.translateOverview(CatalogItemKind.GAME, 1)).willReturn(Optional.empty());

		assertThat(mvc.get().uri("/catalog/GAME/1/translated-overview")).hasStatus(HttpStatus.NOT_FOUND)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
	}

	@Test
	void reportsAFailedTranslationAsUnavailable() {
		given(translationService.translateOverview(CatalogItemKind.GAME, 1))
			.willThrow(new CatalogUnavailableException("secret detail"));

		assertThat(mvc.get().uri("/catalog/GAME/1/translated-overview")).hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
			.bodyText()
			.doesNotContain("secret detail");
	}

	@WithAnonymousUser
	@ParameterizedTest
	@ValueSource(strings = { "/catalog?type=WATCH&query=matrix", "/catalog/MOVIE/603",
			"/catalog/GAME/1/translated-overview" })
	void requiresTheLogin(String uri) {
		assertThat(mvc.get().uri(uri)).hasStatus(HttpStatus.UNAUTHORIZED);
		verifyNoInteractions(catalogService, translationService);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/catalog", "/catalog?type=WATCH", "/catalog?query=matrix", "/catalog?type=WATCH&query= ",
			"/catalog?type=READ&query=matrix", "/catalog/BOOK/1", "/catalog/MOVIE/0", "/catalog/MOVIE/matrix",
			"/catalog/GAME/0/translated-overview", "/catalog/BOOK/1/translated-overview" })
	void rejectsInvalidParameters(String uri) {
		assertThat(mvc.get().uri(uri)).hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		verifyNoInteractions(catalogService, translationService);
	}

	@Test
	void rejectsQueriesOverTheMaximumLength() {
		assertThat(mvc.get().uri("/catalog").param("type", "PLAY").param("query", "a".repeat(101)))
			.hasStatus(HttpStatus.BAD_REQUEST);
		verifyNoInteractions(catalogService);
	}

	@Test
	void reportsAnUnavailableCatalogWithoutInternalDetails() {
		given(catalogService.search(any(), any())).willThrow(new CatalogUnavailableException("secret detail"));

		assertThat(mvc.get().uri("/catalog").param("type", "PLAY").param("query", "zelda"))
			.hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyText()
			.doesNotContain("secret detail");
	}

}
