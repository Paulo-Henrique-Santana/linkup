package com.linkup.config;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.web.util.WebUtils;

final class LoginReturnUrl {

	static final String PARAMETER = "returnUrl";

	private static final String SESSION_ATTRIBUTE = LoginReturnUrl.class.getName();

	private static final Pattern PATH = Pattern.compile("/\\p{Graph}*");

	private LoginReturnUrl() {
	}

	static void save(HttpServletRequest request) {
		String returnUrl = request.getParameter(PARAMETER);
		boolean valid = returnUrl != null && PATH.matcher(returnUrl).matches();
		request.getSession().setAttribute(SESSION_ATTRIBUTE, valid ? returnUrl : null);
	}

	static Optional<String> find(HttpServletRequest request) {
		return Optional.ofNullable((String) WebUtils.getSessionAttribute(request, SESSION_ATTRIBUTE));
	}

}
