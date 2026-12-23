package com.linkup.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import com.linkup.event.EventType;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(CatalogController.class)
class CatalogControllerTests {

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private CatalogService catalogService;

	@Test
	void returnsTheItemsFound() {
		given(catalogService.search(EventType.WATCH, "matrix")).willReturn(List.of(
				new CatalogItem(CatalogItemKind.MOVIE, 603, "Matrix", 1999, "Um hacker.", "https://image/matrix.jpg")));

		assertThat(mvc.get().uri("/catalog").param("type", "WATCH").param("query", "matrix")).hasStatusOk()
			.bodyJson()
			.isStrictlyEqualTo("""
					[{
						"kind": "MOVIE",
						"externalId": 603,
						"title": "Matrix",
						"releaseYear": 1999,
						"overview": "Um hacker.",
						"imageUrl": "https://image/matrix.jpg"
					}]
					""");
	}

	@ParameterizedTest
	@ValueSource(strings = { "/catalog", "/catalog?type=WATCH", "/catalog?query=matrix", "/catalog?type=WATCH&query= ",
			"/catalog?type=READ&query=matrix" })
	void rejectsInvalidParameters(String uri) {
		assertThat(mvc.get().uri(uri)).hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		verifyNoInteractions(catalogService);
	}

	@Test
	void rejectsQueriesOverTheMaximumLength() {
		assertThat(mvc.get().uri("/catalog").param("type", "PLAY").param("query", "a".repeat(101)))
			.hasStatus(HttpStatus.BAD_REQUEST);
		verifyNoInteractions(catalogService);
	}

	@Test
	void reportsAnUnavailableCatalogWithoutInternalDetails() {
		given(catalogService.search(any(), any())).willThrow(new CatalogUnavailableException("secret detail"));

		assertThat(mvc.get().uri("/catalog").param("type", "PLAY").param("query", "zelda"))
			.hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyText()
			.doesNotContain("secret detail");
	}

}
