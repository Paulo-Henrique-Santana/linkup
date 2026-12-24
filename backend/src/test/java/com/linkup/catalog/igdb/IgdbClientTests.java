package com.linkup.catalog.igdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.hamcrest.Matchers.containsString;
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
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.test.web.client.ResponseCreator;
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
		expectRequest("token-1").andExpect(header("Client-ID", "test-id"))
			.andExpect(content().contentType("text/plain;charset=UTF-8"))
			.andExpect(content().string("""
					search "pokémon";
					fields name,cover.image_id,first_release_date,summary,total_rating_count;
					where version_parent = null & game_type = (0,4,8,9,10,11);
					limit 50;
					"""))
			.andRespond(withSuccess("""
					[
						{"id": 1942, "name": "The Witcher 3", "cover": {"id": 9, "image_id": "co1wyy"},
							"first_release_date": 1431993600, "summary": "Geralt."},
						{"id": 7, "name": "Unreleased"}
					]
					""", MediaType.APPLICATION_JSON));
		expectRequest("token-1").andExpect(header("Client-ID", "test-id"))
			.andExpect(content().contentType("text/plain;charset=UTF-8"))
			.andExpect(content().string("""
					fields name,cover.image_id,first_release_date,summary,total_rating_count;
					where version_parent = null & game_type = (0,4,8,9,10,11)
						& (slug ~ "pokemon"* | slug ~ *"-pokemon"* | name ~ "pokémon"* | name ~ *" pokémon"*);
					sort total_rating_count desc;
					limit 20;
					"""))
			.andRespond(withGames());

		assertThat(client.search("pokémon")).containsExactly(
				new CatalogItem(CatalogItemKind.GAME, 1942, "The Witcher 3", 2015, "Geralt.",
						"https://images.igdb.com/igdb/image/upload/t_cover_small_2x/co1wyy.jpg"),
				new CatalogItem(CatalogItemKind.GAME, 7, "Unreleased", null, null, null));
	}

	@Test
	void findsGamesByTheStartOfAWord() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withGames());
		expectRequest("token-1").andRespond(withGames(game(126459, "Valorant", 527)));

		assertThat(client.search("valoran")).extracting(CatalogItem::title).containsExactly("Valorant");
	}

	@Test
	void mergesTheResultsOfBothRequestsByPopularity() {
		respondWithToken("token-1");
		expectRequest("token-1")
			.andRespond(withGames(game(1, "Valor Time", null), game(2, "Men of Valor", 11), game(3, "Valorant", 527)));
		expectRequest("token-1")
			.andRespond(withGames(game(3, "Valorant", 527), game(4, "Tales of Valor", 40), game(2, "Men of Valor", 11)));

		assertThat(client.search("valor")).extracting(CatalogItem::title)
			.containsExactly("Valorant", "Tales of Valor", "Men of Valor", "Valor Time");
	}

	@Test
	void putsTheMostPopularGameWithTheSearchedTitleFirst() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withGames(game(1, "Pokémon GO", null), game(2, "Pokémon GO!", 5)));
		expectRequest("token-1").andRespond(withGames(game(3, "Pokémon Gold", 400), game(2, "Pokémon GO!", 5)));

		assertThat(client.search("pokemon go")).extracting(CatalogItem::title)
			.containsExactly("Pokémon GO!", "Pokémon Gold", "Pokémon GO");
	}

	@Test
	void keepsTheSearchedTitleWhenOtherGamesFillTheList() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withGames(games(1, 49, "Go Kart", 100), game(50, "Go", null)));
		expectRequest("token-1").andRespond(withGames(games(51, 70, "Gone Home", 500)));

		assertThat(client.search("go")).hasSize(20).extracting(CatalogItem::title).startsWith("Go", "Gone Home");
	}

	@Test
	void keepsWholeWordMatchesWhenMorePopularGamesFillTheList() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withGames(games(1, 40, "Mu Clone", null), game(41, "MU Online", 30)));
		expectRequest("token-1").andRespond(withGames(games(51, 70, "Mutant", 100)));

		assertThat(client.search("mu")).hasSize(20)
			.extracting(CatalogItem::title)
			.startsWith("Mutant")
			.containsOnlyOnce("MU Online")
			.endsWith("Mu Clone");
	}

	@Test
	void returnsAtMostTwentyGames() {
		respondWithToken("token-1");
		expectRequest("token-1")
			.andRespond(withGames(IntStream.range(0, 50).mapToObj((id) -> game(id, "Mario " + id, id)).toArray(String[]::new)));
		expectRequest("token-1").andRespond(withGames(game(100, "Super Mario", 100)));

		assertThat(client.search("mario")).hasSize(20)
			.extracting(CatalogItem::title)
			.startsWith("Super Mario", "Mario 49")
			.endsWith("Mario 31");
	}

	@ParameterizedTest
	@ValueSource(strings = { "pokemon lets go", "¡Pokémon: Let's Go!", "pokémon let’s go", "pokémon let´s go",
			"pokémon let`s go" })
	void ignoresAccentsAndPunctuationInTheSlug(String query) {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withGames());
		expectRequest("token-1").andExpect(content().string(containsString("slug ~ \"pokemon-lets-go\"* ")))
			.andRespond(withGames());

		client.search(query);
	}

	@Test
	void sendsOnlyTheWholeWordsRequestWithoutLettersOrDigits() {
		respondWithToken("token-1");
		expectRequest("token-1").andExpect(content().string(startsWith("search \"!!\";")))
			.andRespond(withGames(game(1, "!!", null)));

		assertThat(client.search("!!")).extracting(CatalogItem::title).containsExactly("!!");
	}

	@Test
	void reusesTheTokenBetweenSearches() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withGames());
		expectRequest("token-1").andRespond(withGames());
		expectRequest("token-1").andRespond(withGames());
		expectRequest("token-1").andRespond(withGames());

		client.search("zelda");
		client.search("mario");
	}

	@Test
	void renewsARejectedTokenAndRepeatsTheRequest() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withUnauthorizedRequest());
		respondWithToken("token-2");
		expectRequest("token-2").andRespond(withGames(game(1, "Zelda", null)));
		expectRequest("token-2").andRespond(withGames());

		assertThat(client.search("zelda")).extracting(CatalogItem::title).containsExactly("Zelda");
	}

	@Test
	void failsWhenTheRenewedTokenIsAlsoRejected() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withUnauthorizedRequest());
		respondWithToken("token-2");
		expectRequest("token-2").andRespond(withUnauthorizedRequest());

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.search("zelda"));
	}

	@Test
	void failsWhenTheRateLimitIsReached() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withTooManyRequests());

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.search("zelda"));
	}

	@Test
	void failsWhenOnlyTheSecondRequestFails() {
		respondWithToken("token-1");
		expectRequest("token-1").andRespond(withGames(game(1, "Zelda", null)));
		expectRequest("token-1").andRespond(withTooManyRequests());

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.search("zelda"));
	}

	@Test
	void failsWhenTheCredentialsAreInvalid() {
		server.expect(requestTo("https://id.twitch.tv/oauth2/token")).andRespond(withBadRequest());

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.search("zelda"));
	}

	@Test
	void keepsTheTermInsideTheQuotes() {
		respondWithToken("token-1");
		expectRequest("token-1").andExpect(content().string(startsWith("search \"a  ; fields *; b\";\nfields name,")))
			.andRespond(withGames());
		expectRequest("token-1")
			.andExpect(content().string(containsString("(slug ~ \"a-fields-b\"* | slug ~ *\"-a-fields-b\"* | ")))
			.andExpect(content().string(
					containsString(" | name ~ \"a  ; fields *; b\"* | name ~ *\" a  ; fields *; b\"*);\nsort ")))
			.andRespond(withGames());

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

	private ResponseActions expectRequest(String token) {
		return server.expect(requestTo("https://api.igdb.com/v4/games"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(header("Authorization", "Bearer " + token));
	}

	private static ResponseCreator withGames(String... games) {
		return withSuccess("[" + String.join(",", games) + "]", MediaType.APPLICATION_JSON);
	}

	private static String games(int firstId, int lastId, String name, Integer totalRatingCount) {
		return IntStream.rangeClosed(firstId, lastId)
			.mapToObj((id) -> game(id, name, totalRatingCount))
			.collect(Collectors.joining(","));
	}

	private static String game(int id, String name, Integer totalRatingCount) {
		return "{\"id\": %d, \"name\": \"%s\", \"total_rating_count\": %d}".formatted(id, name, totalRatingCount);
	}

}
