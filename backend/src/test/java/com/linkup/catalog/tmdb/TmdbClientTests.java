package com.linkup.catalog.tmdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import com.linkup.catalog.CatalogItem;
import com.linkup.catalog.CatalogItemKind;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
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
				new CatalogItem(CatalogItemKind.MOVIE, 11, "Guerra nas Estrelas", 1977, "Luke.",
						"https://image.tmdb.org/t/p/w185/movie.jpg"),
				new CatalogItem(CatalogItemKind.SERIES, 11, "Andor", null, "Cassian.", null));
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

		assertThat(client.search("dark")).extracting(CatalogItem::title, CatalogItem::overview)
			.containsExactly(tuple("Escuro", "A dark house."),
					tuple("Dark", "Viagem no tempo."),
					tuple("Sem sinopse", null));
	}

	@Test
	void keepsTheResultsWhenTheEnglishRequestFails() {
		server.expect(requestTo(SEARCH_URL.formatted("dark", "pt-BR"))).andRespond(withSuccess("""
				{"results": [{"id": 1, "media_type": "movie", "title": "Escuro", "overview": ""}]}
				""", MediaType.APPLICATION_JSON));
		server.expect(requestTo(SEARCH_URL.formatted("dark", "en-US"))).andRespond(withServerError());

		assertThat(client.search("dark"))
			.containsExactly(new CatalogItem(CatalogItemKind.MOVIE, 1, "Escuro", null, null, null));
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
	void isConfiguredOnlyWithAnAccessToken() {
		assertThat(client.isConfigured()).isTrue();
		assertThat(new TmdbClient(new TmdbProperties(""), RestClient.builder()).isConfigured()).isFalse();
	}

}
