package com.linkup.catalog;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
class CatalogExceptionHandler {

	@ExceptionHandler
	ProblemDetail handle(CatalogUnavailableException exception) {
		log.warn(exception.getMessage(), exception.getCause());
		return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "The catalog search is unavailable");
	}

}
