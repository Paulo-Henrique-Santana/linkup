package com.linkup.config;

import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, @Value("${linkup.frontend-url}") String frontendUrl) {
		RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();
		return http
			.authorizeHttpRequests((requests) -> requests.requestMatchers("/actuator/health/**")
				.permitAll()
				.anyRequest()
				.authenticated())
			.exceptionHandling(
					(handling) -> handling.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
			.requestCache((cache) -> cache.requestCache(new NullRequestCache()))
			.csrf((csrf) -> csrf.spa().csrfTokenRepository(csrfTokenRepository()))
			.oauth2Login((login) -> login
				.authorizationEndpoint((endpoint) -> endpoint.authorizationRedirectStrategy((request, response, url) -> {
					LoginReturnUrl.save(request);
					redirectStrategy.sendRedirect(request, response, url);
				}))
				.successHandler((request, response, authentication) -> response
					.sendRedirect(frontendUrl + LoginReturnUrl.find(request).orElse("/events/new")))
				.failureHandler((request, response, exception) -> {
					log.warn("The login at {} failed: {}", request.getRequestURI(),
							exception.getMessage().replaceAll("\\p{Cntrl}+", " "));
					response.sendRedirect(failedLoginUrl(frontendUrl, LoginReturnUrl.find(request)));
				}))
			.logout((logout) -> logout
				.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
			.build();
	}

	private static String failedLoginUrl(String frontendUrl, Optional<String> returnUrl) {
		UriComponentsBuilder url = UriComponentsBuilder.fromUriString(frontendUrl).path("/login").queryParam("error");
		return returnUrl
			.map((value) -> url.queryParam(LoginReturnUrl.PARAMETER, "{returnUrl}").encode().buildAndExpand(value))
			.orElseGet(url::build)
			.toUriString();
	}

	private static CookieCsrfTokenRepository csrfTokenRepository() {
		CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		repository.setCookiePath("/");
		return repository;
	}

}
