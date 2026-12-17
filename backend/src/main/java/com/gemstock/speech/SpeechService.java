package com.gemstock.speech;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Text to speech through the ElevenLabs API. Recent clips are cached in memory
 * so replaying the same stone does not spend credits again.
 */
@Service
public class SpeechService {

    private static final Logger log = LoggerFactory.getLogger(SpeechService.class);
    private static final int CACHE_SIZE = 64;

    private final ElevenLabsProperties props;
    private final ObjectMapper mapper;
    private final HttpClient http;
    private final Map<String, byte[]> cache = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, byte[]> eldest) {
            return size() > CACHE_SIZE;
        }
    });

    public SpeechService(ElevenLabsProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public boolean enabled() {
        return props.enabled();
    }

    public byte[] speak(String text) {
        if (!enabled()) {
            throw new SpeechUnavailableException("Voice is not set up on this server");
        }
        byte[] cached = cache.get(text);
        if (cached != null) {
            return cached;
        }
        try {
            String body = mapper.writeValueAsString(Map.of("text", text, "model_id", props.modelId()));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(props.baseUrl() + "/v1/text-to-speech/"
                            + URLEncoder.encode(props.voiceId(), StandardCharsets.UTF_8)
                            + "?output_format=mp3_44100_128"))
                    .timeout(Duration.ofSeconds(30))
                    .header("xi-api-key", props.apiKey())
                    .header("Content-Type", "application/json")
                    .header("Accept", "audio/mpeg")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                log.warn("ElevenLabs returned HTTP {}", response.statusCode());
                throw new SpeechUnavailableException("The voice service is not available right now");
            }
            cache.put(text, response.body());
            return response.body();
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        } catch (IOException ex) {
            throw new SpeechUnavailableException("The voice service could not be reached");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new SpeechUnavailableException("The voice request was interrupted");
        }
    }

    public static class SpeechUnavailableException extends RuntimeException {
        public SpeechUnavailableException(String message) {
            super(message);
        }
    }
}
