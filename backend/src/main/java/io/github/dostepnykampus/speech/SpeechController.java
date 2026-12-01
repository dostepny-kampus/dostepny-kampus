/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Punkt końcowy {@code POST /speech/transcriptions}.
 *
 * <p>Wymagania: US4, BR-8, NFR-57</p>
 *
 * @since 0.1.0
 */
@RestController
public final class SpeechController {

    /** Port usługi rozpoznawania mowy. */
    private final SpeechEngine engine;

    SpeechController(final SpeechEngine engine) {
        this.engine = engine;
    }

    @PostMapping(
        value = "/speech/transcriptions",
        consumes = "audio/wav",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    Map<String, Object> transcribe(final HttpServletRequest request) throws IOException {
        return this.engine.transcribe(request.getInputStream().readAllBytes())
            .<Map<String, Object>>map(text -> Map.of("speechDetected", true, "text", text))
            .orElseGet(() -> Map.of("speechDetected", false));
    }
}
