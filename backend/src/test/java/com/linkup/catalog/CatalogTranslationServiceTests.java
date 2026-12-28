package com.linkup.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.linkup.TestcontainersConfiguration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClientException;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, CatalogTranslationService.class })
class CatalogTranslationServiceTests {

	@Autowired
	private CatalogTranslationService service;

	@Autowired
	private CatalogTranslationRepository repository;

	@Autowired
	private JdbcClient jdbcClient;

	@MockitoBean
	private CatalogService catalogService;

	@MockitoBean
	private CatalogTranslator translator;

	@BeforeEach
	void setUp() {
		given(translator.isConfigured()).willReturn(true);
	}

	@Test
	void translatesTheSameOverviewOnlyOnce() {
		given(catalogService.findDetails(CatalogItemKind.GAME, 1)).willReturn(gameWith("A co-op horror."));
		given(translator.translate("A co-op horror.")).willReturn("Um terror cooperativo.");

		assertThat(service.translateOverview(CatalogItemKind.GAME, 1)).contains(new CatalogTranslatedOverview("Um terror cooperativo."));
		assertThat(service.translateOverview(CatalogItemKind.GAME, 1)).contains(new CatalogTranslatedOverview("Um terror cooperativo."));

		verify(translator, times(1)).translate(any());
	}

	@Test
	void translatesTheOverviewOfAMovie() {
		given(catalogService.findDetails(CatalogItemKind.MOVIE, 1)).willReturn(movieWith("A dark house."));
		given(translator.translate("A dark house.")).willReturn("Uma casa escura.");

		assertThat(service.translateOverview(CatalogItemKind.MOVIE, 1))
			.contains(new CatalogTranslatedOverview("Uma casa escura."));
	}

	@Test
	void doesNotTranslateAMovieWithAPortugueseOverview() {
		given(catalogService.findDetails(CatalogItemKind.MOVIE, 1)).willReturn(movieWith(null));

		assertThat(service.translateOverview(CatalogItemKind.MOVIE, 1)).isEmpty();
		verify(translator, never()).translate(any());
	}

	@ParameterizedTest
	@CsvSource({ "4 months,1", "5 months 1 day,2" })
	void translatesAgainOnlyAnExpiredTranslation(String age, int translations) {
		given(catalogService.findDetails(CatalogItemKind.GAME, 1)).willReturn(gameWith("A co-op horror."));
		given(translator.translate("A co-op horror.")).willReturn("Um terror cooperativo.");
		service.translateOverview(CatalogItemKind.GAME, 1);
		jdbcClient.sql("update catalog_translation set created_at = now() - cast(:age as interval)")
			.param("age", age)
			.update();

		service.translateOverview(CatalogItemKind.GAME, 1);

		verify(translator, times(translations)).translate(any());
	}

	@Test
	void usesTheSavedTranslationWithoutCredentials() {
		given(catalogService.findDetails(CatalogItemKind.GAME, 1)).willReturn(gameWith("A co-op horror."));
		given(translator.translate("A co-op horror.")).willReturn("Um terror cooperativo.");
		service.translateOverview(CatalogItemKind.GAME, 1);
		given(translator.isConfigured()).willReturn(false);

		assertThat(service.translateOverview(CatalogItemKind.GAME, 1)).contains(new CatalogTranslatedOverview("Um terror cooperativo."));
	}

	@Test
	void translatesAgainWhenTheOverviewChanges() {
		given(catalogService.findDetails(CatalogItemKind.GAME, 1)).willReturn(gameWith("Old."))
			.willReturn(gameWith("New."));
		given(translator.translate("Old.")).willReturn("Antiga.");
		given(translator.translate("New.")).willReturn("Nova.");

		assertThat(service.translateOverview(CatalogItemKind.GAME, 1)).contains(new CatalogTranslatedOverview("Antiga."));
		assertThat(service.translateOverview(CatalogItemKind.GAME, 1)).contains(new CatalogTranslatedOverview("Nova."));
	}

	@Test
	void savesNothingWhenTheTranslationFails() {
		RestClientException failure = new RestClientException("quota exceeded");
		given(catalogService.findDetails(CatalogItemKind.GAME, 1)).willReturn(gameWith("A co-op horror."));
		given(translator.translate("A co-op horror.")).willThrow(failure).willReturn("Um terror cooperativo.");

		assertThatExceptionOfType(CatalogUnavailableException.class).isThrownBy(() -> service.translateOverview(CatalogItemKind.GAME, 1))
			.withCause(failure);
		assertThat(service.translateOverview(CatalogItemKind.GAME, 1)).contains(new CatalogTranslatedOverview("Um terror cooperativo."));
	}

	@Test
	void failsWithoutCallingTheTranslatorWhenCredentialsAreMissing() {
		given(catalogService.findDetails(CatalogItemKind.GAME, 1)).willReturn(gameWith("A co-op horror."));
		given(translator.isConfigured()).willReturn(false);

		assertThatExceptionOfType(CatalogUnavailableException.class).isThrownBy(() -> service.translateOverview(CatalogItemKind.GAME, 1));
		verify(translator, never()).translate(any());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	void doesNotTranslateAGameWithoutAnOverview(String overview) {
		given(catalogService.findDetails(CatalogItemKind.GAME, 1)).willReturn(gameWith(overview));

		assertThat(service.translateOverview(CatalogItemKind.GAME, 1)).isEmpty();
		verify(translator, never()).translate(any());
	}

	@Test
	void doesNotTranslateAnUnknownGame() {
		given(catalogService.findDetails(CatalogItemKind.GAME, 1)).willReturn(Optional.empty());

		assertThat(service.translateOverview(CatalogItemKind.GAME, 1)).isEmpty();
	}

	@Test
	void keepsTheFirstOfTwoSimultaneousTranslations() {
		repository.insertIfAbsent("hash", "Primeira.");
		repository.insertIfAbsent("hash", "Segunda.");

		assertThat(repository.findById("hash")).map(CatalogTranslation::getTranslatedText).contains("Primeira.");
	}

	private static Optional<CatalogDetails> gameWith(String overview) {
		return Optional.of(new CatalogGameDetails("Lethal Company", 2023, null, overview, null, 0, List.of(), List.of(),
				List.of(), null, List.of(),
				null, List.of()));
	}

	private static Optional<CatalogDetails> movieWith(String overviewToTranslate) {
		return Optional
			.of(new CatalogWatchDetails("Matrix", 1999, null, overviewToTranslate, null, 0, List.of(), null, null, null,
					null, null));
	}

}
