package com.gemstock.demo;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gemstock.demo")
public record DemoProperties(boolean enabled, String photosDir) {
}
