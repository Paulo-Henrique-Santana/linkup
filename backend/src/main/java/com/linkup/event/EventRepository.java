package com.linkup.event;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface EventRepository extends Repository<Event, Long> {

	Event save(Event event);

	@EntityGraph(attributePaths = "participants.user")
	Optional<Event> findByInviteCode(UUID inviteCode);

	@Modifying
	@Query(nativeQuery = true, value = """
			insert into participant (event_id, user_id)
			select id, :userId from event where invite_code = :inviteCode
			on conflict (event_id, user_id) do nothing
			""")
	void addParticipant(UUID inviteCode, long userId);

}
