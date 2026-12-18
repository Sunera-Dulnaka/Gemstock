package com.gemstock.speech;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gemstock.elevenlabs")
public record ElevenLabsProperties(String apiKey, String voiceId, String modelId, String baseUrl) {

    public boolean enabled() {
        return apiKey != null && !apiKey.isBlank();
    }
}
