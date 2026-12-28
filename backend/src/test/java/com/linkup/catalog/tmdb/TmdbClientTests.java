package com.linkup.catalog.tmdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import com.linkup.catalog.CatalogDetails;
import com.linkup.catalog.CatalogItem;
import com.linkup.catalog.CatalogItemKind;
import com.linkup.catalog.CatalogSeriesStatus;
import com.linkup.catalog.CatalogWatchDetails;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@RestClientTest(components = TmdbClient.class, properties = "linkup.tmdb.access-token=test-token")
@EnableConfigurationProperties(TmdbProperties.class)
class TmdbClientTests {

	private static final String SEARCH_URL = "https://api.themoviedb.org/3/search/multi?query=%s&language=%s&include_adult=false";

	private static final String DETAILS_URL = "https://api.themoviedb.org/3/%s?language=pt-BR&append_to_response=videos,translations&include_video_language=pt-BR,en-US";

	@Autowired
	private TmdbClient client;

	@Autowired
	private MockRestServiceServer server;

	@AfterEach
	void verifyRequests() {
		server.verify();
	}

	@Test
	void mapsMoviesAndSeriesAndIgnoresOtherResults() {
		server.expect(requestTo(SEARCH_URL.formatted("star%20wars", "pt-BR")))
			.andExpect(header("Authorization", "Bearer test-token"))
			.andRespond(withSuccess("""
					{"page": 1, "results": [
						{"id": 11, "media_type": "movie", "title": "Guerra nas Estrelas", "overview": "Luke.",
							"poster_path": "/movie.jpg", "release_date": "1977-05-25", "popularity": 78.0},
						{"id": 11, "media_type": "tv", "name": "Andor", "overview": "Cassian.",
							"poster_path": null, "first_air_date": ""},
						{"id": 1, "media_type": "person", "name": "George Lucas"},
						{"id": 10, "media_type": "collection", "title": "Star Wars Collection"}
					]}
					""", MediaType.APPLICATION_JSON));

		assertThat(client.search("star wars")).containsExactly(
				new CatalogItem(CatalogItemKind.MOVIE, 11, "Guerra nas Estrelas", 1977, "Luke.", false,
						"https://image.tmdb.org/t/p/w185/movie.jpg"),
				new CatalogItem(CatalogItemKind.SERIES, 11, "Andor", null, "Cassian.", false, null));
	}

	@Test
	void usesTheEnglishOverviewWhenThePortugueseOneIsEmpty() {
		server.expect(requestTo(SEARCH_URL.formatted("dark", "pt-BR"))).andRespond(withSuccess("""
				{"results": [
					{"id": 1, "media_type": "movie", "title": "Escuro", "overview": ""},
					{"id": 1, "media_type": "tv", "name": "Dark", "overview": "Viagem no tempo."},
					{"id": 2, "media_type": "movie", "title": "Sem sinopse", "overview": ""}
				]}
				""", MediaType.APPLICATION_JSON));
		server.expect(requestTo(SEARCH_URL.formatted("dark", "en-US"))).andRespond(withSuccess("""
				{"results": [
					{"id": 1, "media_type": "tv", "name": "Dark", "overview": "Time travel."},
					{"id": 1, "media_type": "movie", "title": "Darkness", "overview": "A dark house."},
					{"id": 2, "media_type": "movie", "title": "No overview", "overview": ""}
				]}
				""", MediaType.APPLICATION_JSON));

		assertThat(client.search("dark"))
			.extracting(CatalogItem::title, CatalogItem::overview, CatalogItem::overviewInEnglish)
			.containsExactly(tuple("Escuro", "A dark house.", true),
					tuple("Dark", "Viagem no tempo.", false),
					tuple("Sem sinopse", null, false));
	}

	@Test
	void keepsTheResultsWhenTheEnglishRequestFails() {
		server.expect(requestTo(SEARCH_URL.formatted("dark", "pt-BR"))).andRespond(withSuccess("""
				{"results": [{"id": 1, "media_type": "movie", "title": "Escuro", "overview": ""}]}
				""", MediaType.APPLICATION_JSON));
		server.expect(requestTo(SEARCH_URL.formatted("dark", "en-US"))).andRespond(withServerError());

		assertThat(client.search("dark"))
			.containsExactly(new CatalogItem(CatalogItemKind.MOVIE, 1, "Escuro", null, null, false, null));
	}

	@Test
	void encodesSpecialCharacters() {
		server.expect(requestTo(SEARCH_URL.formatted("tom%20%26%20jerry%3D%7Bx%7D", "pt-BR")))
			.andRespond(withSuccess("{\"results\": []}", MediaType.APPLICATION_JSON));

		assertThat(client.search("tom & jerry={x}")).isEmpty();
	}

	@Test
	void failsWhenTheTokenIsRejected() {
		server.expect(requestTo(SEARCH_URL.formatted("dark", "pt-BR"))).andRespond(withUnauthorizedRequest());

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.search("dark"));
	}

	@Test
	void mapsTheDetailsOfAMovie() {
		server.expect(requestTo(DETAILS_URL.formatted("movie/603")))
			.andExpect(header("Authorization", "Bearer test-token"))
			.andRespond(withSuccess("""
					{"id": 603, "title": "Matrix", "release_date": "1999-03-31", "poster_path": "/matrix.jpg",
						"vote_average": 8.268, "vote_count": 29604, "runtime": 136, "status": "In Production",
						"genres": [{"id": 28, "name": "Ação"}, {"id": 878, "name": "Ficção científica"}],
						"videos": {"results": [
							{"iso_639_1": "pt", "iso_3166_1": "BR", "site": "YouTube", "type": "Trailer",
								"key": "matrix", "official": true, "published_at": "2017-09-12T14:00:00.000Z"}
						]}}
					""", MediaType.APPLICATION_JSON));

		assertThat(client.findDetails(CatalogItemKind.MOVIE, 603))
			.contains(new CatalogWatchDetails("Matrix", 1999, "https://image.tmdb.org/t/p/w185/matrix.jpg", null, 8.268,
					29604, List.of("Ação", "Ficção científica"), 136, null, null, null,
					"https://www.youtube.com/watch?v=matrix"));
	}

	@Test
	void mapsTheDetailsOfASeriesTranslatingTheGenresTmdbLeavesInEnglish() {
		server.expect(requestTo(DETAILS_URL.formatted("tv/1396"))).andRespond(withSuccess("""
				{"id": 1396, "name": "Breaking Bad", "first_air_date": "2008-01-20", "poster_path": "/breaking.jpg",
					"vote_average": 8.96, "vote_count": 19389, "number_of_seasons": 5,
					"number_of_episodes": 62, "status": "Ended", "episode_run_time": [],
					"genres": [{"id": 18, "name": "Drama"}, {"id": 10765, "name": "Sci-Fi & Fantasy"}],
					"videos": {"results": []}}
				""", MediaType.APPLICATION_JSON));

		assertThat(client.findDetails(CatalogItemKind.SERIES, 1396))
			.contains(new CatalogWatchDetails("Breaking Bad", 2008, "https://image.tmdb.org/t/p/w185/breaking.jpg", null,
					8.96, 19389, List.of("Drama", "Ficção científica e fantasia"), null, 5, 62,
					CatalogSeriesStatus.ENDED, null));
	}

	@Test
	void leavesOutTheDetailsTmdbDoesNotKnow() {
		server.expect(requestTo(DETAILS_URL.formatted("movie/1")))
			.andRespond(withSuccess("""
					{"id": 1, "title": "Matrix", "release_date": "", "poster_path": null, "vote_average": 0.0,
						"vote_count": 0, "runtime": 0, "genres": []}
					""", MediaType.APPLICATION_JSON));

		assertThat(client.findDetails(CatalogItemKind.MOVIE, 1))
			.contains(new CatalogWatchDetails("Matrix", null, null, null, null, 0, List.of(), null, null, null, null,
					null));
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			'',				A firehouse.,	A firehouse.
			' ',			A firehouse.,	A firehouse.
			Um quartel.,	A firehouse.,
			'',				'',
			""")
	void findsTheEnglishOverviewOnlyWithoutAPortugueseOne(String portuguese, String english, String overviewToTranslate) {
		server.expect(requestTo(DETAILS_URL.formatted("tv/1"))).andRespond(withSuccess("""
				{"id": 1, "overview": "%s", "translations": {"translations": [
					{"iso_639_1": "es", "iso_3166_1": "ES", "data": {"overview": "Un parque de bomberos."}},
					{"iso_639_1": "en", "iso_3166_1": "GB", "data": {"overview": "A fire station."}},
					{"iso_639_1": "en", "iso_3166_1": "US", "data": {"overview": "%s"}}
				]}}
				""".formatted(portuguese, english), MediaType.APPLICATION_JSON));

		assertThat(client.findDetails(CatalogItemKind.SERIES, 1)).get()
			.extracting(CatalogDetails::overviewToTranslate)
			.isEqualTo(overviewToTranslate);
	}

	@ParameterizedTest
	@CsvSource({ "Planned,PLANNED", "In Production,IN_PRODUCTION", "Returning Series,AIRING", "Ended,ENDED",
			"Canceled,CANCELED", "Pilot," })
	void mapsTheStatusOfASeries(String tmdbStatus, CatalogSeriesStatus status) {
		server.expect(requestTo(DETAILS_URL.formatted("tv/1")))
			.andRespond(withSuccess("{\"id\": 1, \"status\": \"%s\"}".formatted(tmdbStatus), MediaType.APPLICATION_JSON));

		assertThat(client.findDetails(CatalogItemKind.SERIES, 1)).get(type(CatalogWatchDetails.class))
			.extracting(CatalogWatchDetails::seriesStatus)
			.isEqualTo(status);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"""
					{"key": "best", "iso_639_1": "pt", "site": "YouTube", "type": "Trailer", "official": false},
					{"key": "x", "iso_639_1": "en", "site": "YouTube", "type": "Trailer", "official": true}
					""",
			"""
					{"key": "x", "iso_639_1": "pt", "site": "YouTube", "type": "Trailer", "official": false,
						"published_at": "2016-01-01T00:00:00.000Z"},
					{"key": "best", "iso_639_1": "pt", "site": "YouTube", "type": "Trailer", "official": true,
						"published_at": "2020-01-01T00:00:00.000Z"}
					""",
			"""
					{"key": "x", "iso_639_1": "pt", "site": "YouTube", "type": "Trailer", "official": true,
						"published_at": "2025-06-01T00:00:00.000Z"},
					{"key": "best", "iso_639_1": "pt", "site": "YouTube", "type": "Trailer", "official": true,
						"published_at": "2016-06-30T00:00:00.000Z"},
					{"key": "x", "iso_639_1": "pt", "site": "YouTube", "type": "Trailer", "official": true}
					""",
			"""
					{"key": "x", "iso_639_1": "pt", "site": "Vimeo", "type": "Trailer", "official": true},
					{"key": "x", "iso_639_1": "pt", "site": "YouTube", "type": "Teaser", "official": true},
					{"key": "best", "iso_639_1": "en", "site": "YouTube", "type": "Trailer", "official": true}
					""" })
	void choosesTheOldestOfficialTrailerPreferringPortuguese(String videos) {
		server.expect(requestTo(DETAILS_URL.formatted("tv/1")))
			.andRespond(withSuccess("{\"id\": 1, \"videos\": {\"results\": [%s]}}".formatted(videos),
					MediaType.APPLICATION_JSON));

		assertThat(client.findDetails(CatalogItemKind.SERIES, 1)).get(type(CatalogWatchDetails.class))
			.extracting(CatalogWatchDetails::trailerUrl)
			.isEqualTo("https://www.youtube.com/watch?v=best");
	}

	@Test
	void findsNoDetailsForAnUnknownItem() {
		server.expect(requestTo(DETAILS_URL.formatted("movie/1"))).andRespond(withResourceNotFound());

		assertThat(client.findDetails(CatalogItemKind.MOVIE, 1)).isEmpty();
	}

	@Test
	void failsWhenTheDetailsRequestFails() {
		server.expect(requestTo(DETAILS_URL.formatted("movie/1"))).andRespond(withServerError());

		assertThatExceptionOfType(RestClientException.class)
			.isThrownBy(() -> client.findDetails(CatalogItemKind.MOVIE, 1));
	}

	@Test
	void isConfiguredOnlyWithAnAccessToken() {
		assertThat(client.isConfigured()).isTrue();
		assertThat(new TmdbClient(new TmdbProperties(""), RestClient.builder()).isConfigured()).isFalse();
	}

}
