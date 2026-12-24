package com.linkup.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class CatalogTranslation {

	@Id
	private String sourceHash;

	private String translatedText;

}
