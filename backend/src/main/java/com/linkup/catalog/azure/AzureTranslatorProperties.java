package com.linkup.catalog.azure;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("linkup.azure-translator")
record AzureTranslatorProperties(@DefaultValue("") String key) {
}
