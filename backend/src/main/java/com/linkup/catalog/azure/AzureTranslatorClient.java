package com.linkup.catalog.azure;

import com.linkup.catalog.CatalogTranslator;
import com.linkup.catalog.azure.AzureTranslationResponse.Translation;
import java.util.stream.Stream;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class AzureTranslatorClient implements CatalogTranslator {

	private final AzureTranslatorProperties properties;

	private final RestClient restClient;

	AzureTranslatorClient(AzureTranslatorProperties properties, RestClient.Builder restClientBuilder) {
		this.properties = properties;
		this.restClient = restClientBuilder.baseUrl("https://api.cognitive.microsofttranslator.com")
			.defaultHeader("Ocp-Apim-Subscription-Key", properties.key())
			.build();
	}

	@Override
	public boolean isConfigured() {
		return StringUtils.hasText(properties.key());
	}

	@Override
	public String translate(String text) {
		AzureTranslationResponse response = restClient.post()
			.uri("/translate?api-version=2026-06-06")
			.contentType(MediaType.APPLICATION_JSON)
			.accept(MediaType.APPLICATION_JSON)
			.body(AzureTranslationRequest.of(text, "en", "pt-BR"))
			.retrieve()
			.body(AzureTranslationResponse.class);
		return Stream.ofNullable(response)
			.flatMap((body) -> body.value().stream())
			.flatMap((result) -> result.translations().stream())
			.map(Translation::text)
			.filter(StringUtils::hasText)
			.findFirst()
			.orElseThrow(() -> new RestClientException("Azure returned no translation"));
	}

}
