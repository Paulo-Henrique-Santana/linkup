package com.linkup.catalog.igdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import com.linkup.catalog.CatalogItem;
import com.linkup.catalog.CatalogItemKind;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@RestClientTest(components = IgdbClient.class,
		properties = { "linkup.igdb.client-id=test-id", "linkup.igdb.client-secret=test-secret" })
@EnableConfigurationProperties(IgdbProperties.class)
@DirtiesContext(classMode = ClassMode.AFTER_EACH_TEST_METHOD)
class IgdbClientTests {

	@Autowired
	private IgdbClient client;

	@Autowired
	private MockRestServiceServer server;

	@AfterEach
	void verifyRequests() {
		server.verify();
	}

	@Test
	void mapsGames() {
		respondWithToken("token-1");
		expectSearch("token-1").andExpect(header("Client-ID", "test-id"))
			.andExpect(content().contentType("text/plain;charset=UTF-8"))
			.andExpect(content().string("""
					search "pokémon";
					fields name,cover.image_id,first_release_date,summary;
					where version_parent = null & game_type = (0,4,8,9,10,11);
					limit 20;
					"""))
			.andRespond(withSuccess("""
					[
						{"id": 1942, "name": "The Witcher 3", "cover": {"id": 9, "image_id": "co1wyy"},
							"first_release_date": 1431993600, "summary": "Geralt."},
						{"id": 7, "name": "Unreleased"}
					]
					""", MediaType.APPLICATION_JSON));

		assertThat(client.search("pokémon")).containsExactly(
				new CatalogItem(CatalogItemKind.GAME, 1942, "The Witcher 3", 2015, "Geralt.",
						"https://images.igdb.com/igdb/image/upload/t_cover_small_2x/co1wyy.jpg"),
				new CatalogItem(CatalogItemKind.GAME, 7, "Unreleased", null, null, null));
	}

	@Test
	void reusesTheTokenBetweenSearches() {
		respondWithToken("token-1");
		expectSearch("token-1").andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
		expectSearch("token-1").andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

		client.search("zelda");
		client.search("mario");
	}

	@Test
	void renewsARejectedTokenAndRepeatsTheSearch() {
		respondWithToken("token-1");
		expectSearch("token-1").andRespond(withUnauthorizedRequest());
		respondWithToken("token-2");
		expectSearch("token-2").andRespond(withSuccess("[{\"id\": 1, \"name\": \"Zelda\"}]", MediaType.APPLICATION_JSON));

		assertThat(client.search("zelda")).extracting(CatalogItem::title).containsExactly("Zelda");
	}

	@Test
	void failsWhenTheRenewedTokenIsAlsoRejected() {
		respondWithToken("token-1");
		expectSearch("token-1").andRespond(withUnauthorizedRequest());
		respondWithToken("token-2");
		expectSearch("token-2").andRespond(withUnauthorizedRequest());

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.search("zelda"));
	}

	@Test
	void failsWhenTheRateLimitIsReached() {
		respondWithToken("token-1");
		expectSearch("token-1").andRespond(withTooManyRequests());

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.search("zelda"));
	}

	@Test
	void failsWhenTheCredentialsAreInvalid() {
		server.expect(requestTo("https://id.twitch.tv/oauth2/token")).andRespond(withBadRequest());

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.search("zelda"));
	}

	@Test
	void keepsTheTermInsideTheSearchClause() {
		respondWithToken("token-1");
		expectSearch("token-1").andExpect(content().string(startsWith("search \"a  ; fields *; b\";\nfields name,")))
			.andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

		client.search("a\"\\; fields *;\nb\"");
	}

	@Test
	void doesNotSearchForATermWithoutSearchableCharacters() {
		assertThat(client.search("\"\\")).isEmpty();
	}

	@Test
	void isConfiguredOnlyWithBothCredentials() {
		assertThat(client.isConfigured()).isTrue();
		assertThat(new IgdbClient(new IgdbProperties("id", ""), RestClient.builder()).isConfigured()).isFalse();
		assertThat(new IgdbClient(new IgdbProperties("", "secret"), RestClient.builder()).isConfigured()).isFalse();
	}

	private void respondWithToken(String token) {
		server.expect(requestTo("https://id.twitch.tv/oauth2/token"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(content().formDataContains(Map.of("client_id", "test-id", "client_secret", "test-secret",
					"grant_type", "client_credentials")))
			.andRespond(withSuccess("{\"access_token\": \"%s\", \"expires_in\": 5011271, \"token_type\": \"bearer\"}"
				.formatted(token), MediaType.APPLICATION_JSON));
	}

	private ResponseActions expectSearch(String token) {
		return server.expect(requestTo("https://api.igdb.com/v4/games"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(header("Authorization", "Bearer " + token));
	}

}
