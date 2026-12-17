package com.gemstock.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gemstock.storage")
public record StorageProperties(String dir) {
}
