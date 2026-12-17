package com.gemstock.auth;

/** The authenticated seller attached to each request by {@link JwtAuthFilter}. */
public record CurrentSeller(Long id, String email) {
}
