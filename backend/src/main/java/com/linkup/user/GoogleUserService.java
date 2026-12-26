package com.linkup.user;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class GoogleUserService extends OidcUserService {

	private final UserService userService;

	@Override
	public OidcUser loadUser(OidcUserRequest userRequest) {
		OidcUser user = super.loadUser(userRequest);
		userService.saveOnLogin(userRequest.getClientRegistration().getRegistrationId(), user.getName(), name(user),
				user.getPicture());
		return user;
	}

	private static String name(OidcUser user) {
		String name = user.getFullName();
		String email = user.getEmail();
		return name == null && email != null ? email.split("@")[0] : name;
	}

}
