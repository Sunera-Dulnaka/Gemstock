package com.gemstock.speech;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.gemstock.auth.CurrentSeller;
import com.gemstock.common.ApiError;
import com.gemstock.speech.SpeechService.SpeechUnavailableException;
import com.gemstock.stone.StoneService;

@RestController
public class SpeechController {

    private final SpeechService speech;
    private final StoneService stones;

    public SpeechController(SpeechService speech, StoneService stones) {
        this.speech = speech;
        this.stones = stones;
    }

    /** What the server can do, so the app can show or hide optional buttons. */
    @GetMapping("/api/features")
    public Map<String, Boolean> features() {
        return Map.of("voice", speech.enabled());
    }

    @GetMapping("/api/stones/{id}/speech-text")
    public Map<String, String> text(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id) {
        return Map.of("text", SpeechText.describe(stones.get(seller, id)));
    }

    @GetMapping(value = "/api/stones/{id}/speech", produces = "audio/mpeg")
    public ResponseEntity<byte[]> speak(@AuthenticationPrincipal CurrentSeller seller, @PathVariable Long id) {
        byte[] audio = speech.speak(SpeechText.describe(stones.get(seller, id)));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("audio/mpeg")).body(audio);
    }

    @ExceptionHandler(SpeechUnavailableException.class)
    ResponseEntity<ApiError> unavailable(SpeechUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiError.of(503, "Service Unavailable", ex.getMessage()));
    }
}
