package com.supermarket.common.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Where uploaded files are kept ({@code supermarket.storage.*}): for now a folder on the server. */
@ConfigurationProperties(prefix = "supermarket.storage")
public record StorageProperties(String root) {
}
