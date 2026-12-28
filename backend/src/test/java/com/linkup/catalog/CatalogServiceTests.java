package com.linkup.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.linkup.event.EventType;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

class CatalogServiceTests {

	private final CatalogSource watchSource = mock();

	private final CatalogSource playSource = mock();

	private CatalogService service;

	@BeforeEach
	void setUp() {
		given(watchSource.eventType()).willReturn(EventType.WATCH);
		given(playSource.eventType()).willReturn(EventType.PLAY);
		service = new CatalogService(List.of(watchSource, playSource));
	}

	@Test
	void searchesOnlyTheSourceOfTheEventType() {
		CatalogItem item = new CatalogItem(CatalogItemKind.GAME, 1, "Zelda", null, null, false, null);
		given(playSource.isConfigured()).willReturn(true);
		given(playSource.search("zelda")).willReturn(List.of(item));

		assertThat(service.search(EventType.PLAY, " zelda ")).containsExactly(item);
		verify(watchSource, never()).search(any());
	}

	@Test
	void failsWithoutCallingTheSourceWhenCredentialsAreMissing() {
		assertThatExceptionOfType(CatalogUnavailableException.class)
			.isThrownBy(() -> service.search(EventType.WATCH, "matrix"));
		verify(watchSource, never()).search(any());
	}

	@Test
	void translatesRequestFailures() {
		RestClientException failure = new RestClientException("timeout");
		given(watchSource.isConfigured()).willReturn(true);
		given(watchSource.search("matrix")).willThrow(failure);

		assertThatExceptionOfType(CatalogUnavailableException.class)
			.isThrownBy(() -> service.search(EventType.WATCH, "matrix"))
			.withCause(failure);
	}

	@Test
	void doesNotRepeatTheRequestOfTheSameSearch() {
		given(watchSource.isConfigured()).willReturn(true);
		given(watchSource.search("matrix")).willReturn(List.of());

		service.search(EventType.WATCH, "matrix");
		service.search(EventType.WATCH, " Matrix ");

		verify(watchSource, times(1)).search("matrix");
	}

	@Test
	void keepsTheSearchesOfEachTypeApart() {
		CatalogItem movie = new CatalogItem(CatalogItemKind.MOVIE, 1, "Tomb Raider", 2018, null, false, null);
		CatalogItem game = new CatalogItem(CatalogItemKind.GAME, 1, "Tomb Raider", 2013, null, false, null);
		given(watchSource.isConfigured()).willReturn(true);
		given(playSource.isConfigured()).willReturn(true);
		given(watchSource.search("tomb raider")).willReturn(List.of(movie));
		given(playSource.search("tomb raider")).willReturn(List.of(game));

		assertThat(service.search(EventType.WATCH, "tomb raider")).containsExactly(movie);
		assertThat(service.search(EventType.PLAY, "tomb raider")).containsExactly(game);
	}

	@Test
	void findsTheDetailsOnlyOnceInTheSourceOfTheKind() {
		CatalogDetails movie = details(136);
		CatalogDetails series = details(null);
		given(watchSource.isConfigured()).willReturn(true);
		given(watchSource.findDetails(CatalogItemKind.MOVIE, 603)).willReturn(Optional.of(movie));
		given(watchSource.findDetails(CatalogItemKind.SERIES, 603)).willReturn(Optional.of(series));

		assertThat(service.findDetails(CatalogItemKind.MOVIE, 603)).contains(movie);
		assertThat(service.findDetails(CatalogItemKind.MOVIE, 603)).contains(movie);
		assertThat(service.findDetails(CatalogItemKind.SERIES, 603)).contains(series);

		verify(watchSource, times(1)).findDetails(CatalogItemKind.MOVIE, 603);
		verify(playSource, never()).findDetails(any(), anyLong());
	}

	@Test
	void translatesDetailsFailuresAndRepeatsTheRequest() {
		CatalogDetails movie = details(136);
		given(watchSource.isConfigured()).willReturn(true);
		given(watchSource.findDetails(CatalogItemKind.MOVIE, 603)).willThrow(new RestClientException("timeout"))
			.willReturn(Optional.of(movie));

		assertThatExceptionOfType(CatalogUnavailableException.class)
			.isThrownBy(() -> service.findDetails(CatalogItemKind.MOVIE, 603));
		assertThat(service.findDetails(CatalogItemKind.MOVIE, 603)).contains(movie);
	}

	@Test
	void doesNotFindDetailsWithoutCredentials() {
		assertThatExceptionOfType(CatalogUnavailableException.class)
			.isThrownBy(() -> service.findDetails(CatalogItemKind.MOVIE, 603));
		verify(watchSource, never()).findDetails(any(), anyLong());
	}

	private static CatalogDetails details(Integer runtimeMinutes) {
		return new CatalogWatchDetails("Matrix", 1999, null, null, 8.3, 100, List.of("Ação"), runtimeMinutes, null, null,
				null, null);
	}

	@Test
	void repeatsTheRequestAfterAFailure() {
		given(watchSource.isConfigured()).willReturn(true);
		given(watchSource.search("matrix")).willThrow(new RestClientException("timeout")).willReturn(List.of());

		assertThatExceptionOfType(CatalogUnavailableException.class)
			.isThrownBy(() -> service.search(EventType.WATCH, "matrix"));
		assertThat(service.search(EventType.WATCH, "matrix")).isEmpty();
	}

}
