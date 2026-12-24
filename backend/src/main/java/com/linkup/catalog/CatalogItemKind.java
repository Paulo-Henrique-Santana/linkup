package com.linkup.catalog;

import com.linkup.event.EventType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CatalogItemKind {

	MOVIE(EventType.WATCH), SERIES(EventType.WATCH), GAME(EventType.PLAY);

	private final EventType eventType;

}
