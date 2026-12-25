package com.linkup.user;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class AppUser {

	@Id
	private Long id;

	private String discordId;

	private String name;

	private String avatarUrl;

}
