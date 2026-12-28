package com.linkup.event;

import com.linkup.catalog.CatalogItemKind;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

record NewSuggestedItem(@NotNull CatalogItemKind kind, @Positive long externalId) {
}
