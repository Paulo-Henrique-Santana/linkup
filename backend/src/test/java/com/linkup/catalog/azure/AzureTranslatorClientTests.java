package com.linkup.catalog.azure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@RestClientTest(components = AzureTranslatorClient.class, properties = "linkup.azure-translator.key=test-key")
@EnableConfigurationProperties(AzureTranslatorProperties.class)
class AzureTranslatorClientTests {

	@Autowired
	private AzureTranslatorClient client;

	@Autowired
	private MockRestServiceServer server;

	@Test
	void translatesFromEnglishToBrazilianPortuguese() {
		expectRequest().andExpect(header("Ocp-Apim-Subscription-Key", "test-key")).andExpect(content().json("""
				{"inputs": [{"text": "A \\"co-op\\" horror.", "language": "en", "targets": [{"language": "pt-BR"}]}]}
				""")).andRespond(withSuccess("""
				{"value": [{"translations": [
					{"language": "pt", "text": "Um terror \\"cooperativo\\".", "sourceCharacters": 17}
				]}]}
				""", MediaType.APPLICATION_JSON));

		assertThat(client.translate("A \"co-op\" horror.")).isEqualTo("Um terror \"cooperativo\".");
	}

	@ParameterizedTest
	@EnumSource(value = HttpStatus.class,
			names = { "UNAUTHORIZED", "FORBIDDEN", "TOO_MANY_REQUESTS", "SERVICE_UNAVAILABLE" })
	void failsWhenTheRequestIsRefused(HttpStatus status) {
		expectRequest().andRespond(withStatus(status));

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.translate("A co-op horror."));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{\"value\": []}", "{\"value\": [{\"translations\": []}]}",
			"{\"value\": [{\"translations\": [{\"text\": \" \"}]}]}" })
	void failsWithoutATranslationInTheResponse(String response) {
		expectRequest().andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> client.translate("A co-op horror."));
	}

	@Test
	void isConfiguredOnlyWithAKey() {
		assertThat(client.isConfigured()).isTrue();
		assertThat(new AzureTranslatorClient(new AzureTranslatorProperties(""), RestClient.builder()).isConfigured())
			.isFalse();
	}

	private ResponseActions expectRequest() {
		return server
			.expect(requestTo("https://api.cognitive.microsofttranslator.com/translate?api-version=2026-06-06"))
			.andExpect(method(HttpMethod.POST));
	}

}
