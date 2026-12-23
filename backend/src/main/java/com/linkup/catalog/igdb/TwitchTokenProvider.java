package com.linkup.catalog.igdb;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class TwitchTokenProvider {

	private static final Duration RENEWAL_MARGIN = Duration.ofMinutes(5);

	private static final Duration MAX_WAIT = Duration.ofSeconds(2);

	private final IgdbProperties properties;

	private final RestClient restClient;

	private final InstantSource clock;

	private final ReentrantLock lock = new ReentrantLock();

	private String token;

	private Instant renewAt;

	TwitchTokenProvider(IgdbProperties properties, RestClient.Builder restClientBuilder, InstantSource clock) {
		this.properties = properties;
		this.restClient = restClientBuilder.baseUrl("https://id.twitch.tv/oauth2").build();
		this.clock = clock;
	}

	String token() {
		return tokenOtherThan(null);
	}

	String tokenOtherThan(String rejectedToken) {
		acquireLock();
		try {
			if (token == null || token.equals(rejectedToken) || !clock.instant().isBefore(renewAt)) {
				renew();
			}
			return token;
		}
		finally {
			lock.unlock();
		}
	}

	private void acquireLock() {
		try {
			if (!lock.tryLock(MAX_WAIT.toMillis(), TimeUnit.MILLISECONDS)) {
				throw new RestClientException("Timed out waiting for the Twitch access token");
			}
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new RestClientException("Interrupted while waiting for the Twitch access token", exception);
		}
	}

	private void renew() {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("client_id", properties.clientId());
		form.add("client_secret", properties.clientSecret());
		form.add("grant_type", "client_credentials");
		TwitchToken response = restClient.post()
			.uri("/token")
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.body(form)
			.retrieve()
			.body(TwitchToken.class);
		if (response == null || !StringUtils.hasText(response.accessToken())) {
			throw new RestClientException("Twitch returned no access token");
		}
		token = response.accessToken();
		renewAt = clock.instant().plusSeconds(response.expiresIn()).minus(RENEWAL_MARGIN);
	}

}
