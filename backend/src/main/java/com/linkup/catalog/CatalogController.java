package com.linkup.catalog;

import com.linkup.event.EventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/catalog")
@RequiredArgsConstructor
class CatalogController {

	private final CatalogService catalogService;

	private final CatalogTranslationService translationService;

	@GetMapping
	List<CatalogItem> search(@RequestParam EventType type, @RequestParam @NotBlank @Size(max = 100) String query) {
		return catalogService.search(type, query);
	}

	@GetMapping("/{kind}/{externalId}")
	CatalogDetails findDetails(@PathVariable CatalogItemKind kind, @PathVariable @Positive long externalId) {
		return catalogService.findDetails(kind, externalId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	@GetMapping("/{kind}/{externalId}/translated-overview")
	CatalogTranslatedOverview translateOverview(@PathVariable CatalogItemKind kind,
			@PathVariable @Positive long externalId) {
		return translationService.translateOverview(kind, externalId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

}
