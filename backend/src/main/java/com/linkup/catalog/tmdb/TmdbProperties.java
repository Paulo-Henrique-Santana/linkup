package com.linkup.catalog.tmdb;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("linkup.tmdb")
record TmdbProperties(@DefaultValue("") String accessToken) {
}
