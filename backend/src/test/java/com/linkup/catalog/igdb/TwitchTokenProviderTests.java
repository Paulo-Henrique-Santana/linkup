package com.linkup.catalog.igdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class TwitchTokenProviderTests {

	private static final Duration LIFETIME = Duration.ofDays(60);

	private Instant now = Instant.parse("2026-01-01T00:00:00Z");

	private final RestClient.Builder restClientBuilder = RestClient.builder();

	private final MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();

	private final TwitchTokenProvider provider = new TwitchTokenProvider(new IgdbProperties("id", "secret"),
			restClientBuilder, () -> now);

	@AfterEach
	void verifyRequests() {
		server.verify();
	}

	@Test
	void renewsTheTokenShortlyBeforeItExpires() {
		respondWith(token("token-1"));
		respondWith(token("token-2"));

		assertThat(provider.token()).isEqualTo("token-1");
		now = now.plus(LIFETIME).minus(Duration.ofMinutes(6));
		assertThat(provider.token()).isEqualTo("token-1");
		now = now.plus(Duration.ofMinutes(1));
		assertThat(provider.token()).isEqualTo("token-2");
	}

	@Test
	void renewsOnlyTheTokenThatWasRejected() {
		respondWith(token("token-1"));
		respondWith(token("token-2"));

		provider.token();
		assertThat(provider.tokenOtherThan("token-1")).isEqualTo("token-2");
		assertThat(provider.tokenOtherThan("token-1")).isEqualTo("token-2");
	}

	@Test
	void triesAgainAfterAFailure() {
		respondWith(withServerError());
		respondWith(token("token-1"));

		assertThatExceptionOfType(RestClientException.class).isThrownBy(provider::token);
		assertThat(provider.token()).isEqualTo("token-1");
	}

	@Test
	void doesNotQueueBehindASlowRequest() throws InterruptedException {
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch finish = new CountDownLatch(1);
		respondWith((request) -> {
			started.countDown();
			try {
				finish.await();
			}
			catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
			return token("token-1").createResponse(request);
		});
		Thread slowRequest = Thread.startVirtualThread(provider::token);
		started.await();

		assertThatExceptionOfType(RestClientException.class).isThrownBy(provider::token)
			.withMessageContaining("Timed out");

		finish.countDown();
		slowRequest.join();
		assertThat(provider.token()).isEqualTo("token-1");
	}

	private void respondWith(ResponseCreator response) {
		server.expect(requestTo("https://id.twitch.tv/oauth2/token")).andRespond(response);
	}

	private static ResponseCreator token(String token) {
		return withSuccess("{\"access_token\": \"%s\", \"expires_in\": %d, \"token_type\": \"bearer\"}".formatted(token,
				LIFETIME.toSeconds()), MediaType.APPLICATION_JSON);
	}

}
