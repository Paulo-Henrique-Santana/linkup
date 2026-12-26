package com.linkup.catalog;

import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

interface CatalogTranslationRepository extends Repository<CatalogTranslation, String> {

	Optional<CatalogTranslation> findById(String sourceHash);

	@Modifying
	@Transactional
	@Query(nativeQuery = true, value = """
			insert into catalog_translation (source_hash, translated_text)
			values (:sourceHash, :translatedText)
			on conflict (source_hash) do nothing
			""")
	void insertIfAbsent(String sourceHash, String translatedText);

	@Modifying
	@Transactional
	@Query(nativeQuery = true, value = "delete from catalog_translation where created_at < now() - interval '5 months'")
	void deleteExpired();

}
