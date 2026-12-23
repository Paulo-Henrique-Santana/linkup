package com.linkup.catalog.igdb;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("linkup.igdb")
record IgdbProperties(@DefaultValue("") String clientId, @DefaultValue("") String clientSecret) {
}
