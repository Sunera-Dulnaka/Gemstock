package com.gemstock.common;

import java.time.Instant;
import java.util.Map;

/** Uniform error body returned by every endpoint. */
public record ApiError(int status, String error, String message, Map<String, String> fields, Instant timestamp) {

    public static ApiError of(int status, String error, String message) {
        return new ApiError(status, error, message, null, Instant.now());
    }

    public static ApiError withFields(int status, String error, String message, Map<String, String> fields) {
        return new ApiError(status, error, message, fields, Instant.now());
    }
}
