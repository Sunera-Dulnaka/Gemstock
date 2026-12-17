package com.gemstock.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gemstock.jwt")
public record JwtProperties(String secret, long ttlHours) {
}
