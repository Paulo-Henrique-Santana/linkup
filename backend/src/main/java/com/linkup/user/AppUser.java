package com.linkup.user;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser {

	@Id
	private Long id;

	private String provider;

	private String providerUserId;

	private String name;

	private String avatarUrl;

}
