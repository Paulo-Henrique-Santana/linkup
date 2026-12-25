package com.linkup.user;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

@Service
@RequiredArgsConstructor
class DiscordUserService extends DefaultOAuth2UserService {

	private static final String AVATAR_URL = "https://cdn.discordapp.com/avatars/%s/%s.png";

	private final AppUserRepository repository;

	@Override
	public OAuth2User loadUser(OAuth2UserRequest userRequest) {
		OAuth2User user = super.loadUser(userRequest);
		try {
			repository.insertOrUpdate(user.getName(), name(user), avatarUrl(user));
		}
		catch (DataAccessException | TransactionException exception) {
			throw new InternalAuthenticationServiceException("The user could not be saved", exception);
		}
		return user;
	}

	private static String name(OAuth2User user) {
		String displayName = user.getAttribute("global_name");
		return displayName != null ? displayName : user.getAttribute("username");
	}

	private static String avatarUrl(OAuth2User user) {
		String avatar = user.getAttribute("avatar");
		return avatar != null ? AVATAR_URL.formatted(user.getName(), avatar) : null;
	}

}
