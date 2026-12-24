package com.linkup.catalog.azure;

import java.util.List;

record AzureTranslationResponse(List<Result> value) {

	record Result(List<Translation> translations) {
	}

	record Translation(String text) {
	}

}
