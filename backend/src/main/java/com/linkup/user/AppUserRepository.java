package com.linkup.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

interface AppUserRepository extends Repository<AppUser, Long> {

	Optional<AppUser> findByDiscordId(String discordId);

	@Modifying
	@Transactional
	@Query(nativeQuery = true, value = """
			insert into app_user (discord_id, name, avatar_url)
			values (:discordId, :name, :avatarUrl)
			on conflict (discord_id) do update
			set name = excluded.name, avatar_url = excluded.avatar_url
			""")
	void insertOrUpdate(String discordId, String name, String avatarUrl);

}
