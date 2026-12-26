package com.linkup.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

interface AppUserRepository extends Repository<AppUser, Long> {

	Optional<AppUser> findByProviderAndProviderUserId(String provider, String providerUserId);

	@Modifying
	@Transactional
	@Query(nativeQuery = true, value = """
			insert into app_user (provider, provider_user_id, name, avatar_url)
			values (:provider, :providerUserId, :name, :avatarUrl)
			on conflict (provider, provider_user_id) do update
			set name = excluded.name, avatar_url = excluded.avatar_url
			""")
	void insertOrUpdate(String provider, String providerUserId, String name, String avatarUrl);

}
