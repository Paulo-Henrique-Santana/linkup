package com.linkup.catalog.igdb;

import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

@JsonNaming(SnakeCaseStrategy.class)
record TwitchToken(String accessToken, long expiresIn) {
}
