package com.linkup.catalog;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;

@Service
@RequiredArgsConstructor
class CatalogTranslationService {

	private final CatalogService catalogService;

	private final CatalogTranslator translator;

	private final CatalogTranslationRepository repository;

	Optional<CatalogTranslatedOverview> translateGameOverview(long externalId) {
		return catalogService.findDetails(CatalogItemKind.GAME, externalId)
			.map(CatalogGameDetails.class::cast)
			.map(CatalogGameDetails::overview)
			.filter(StringUtils::hasText)
			.map((overview) -> new CatalogTranslatedOverview(translate(overview)));
	}

	private String translate(String text) {
		String sourceHash = hash(text);
		return repository.findById(sourceHash).map(CatalogTranslation::getTranslatedText).orElseGet(() -> {
			String translatedText = requestTranslation(text);
			repository.insertIfAbsent(sourceHash, translatedText);
			return translatedText;
		});
	}

	private String requestTranslation(String text) {
		if (!translator.isConfigured()) {
			throw new CatalogUnavailableException("Missing API credentials for the translator");
		}
		try {
			return translator.translate(text);
		}
		catch (RestClientException exception) {
			throw new CatalogUnavailableException("The translation request failed", exception);
		}
	}

	private static String hash(String text) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException(exception);
		}
	}

}
