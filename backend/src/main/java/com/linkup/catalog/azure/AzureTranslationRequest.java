package com.linkup.catalog.azure;

import java.util.List;

record AzureTranslationRequest(List<Input> inputs) {

	static AzureTranslationRequest of(String text, String sourceLanguage, String targetLanguage) {
		return new AzureTranslationRequest(
				List.of(new Input(text, sourceLanguage, List.of(new Target(targetLanguage)))));
	}

	record Input(String text, String language, List<Target> targets) {
	}

	record Target(String language) {
	}

}
