/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.dostepnykampus.speech.application.SpeechService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.jspecify.annotations.Nullable;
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

    /** Serwis walidujący i rozpoznający mowę. */
    private final SpeechService service;

    SpeechController(final SpeechService service) {
        this.service = service;
    }

    @PostMapping(
        value = "/speech/transcriptions",
        consumes = "audio/wav",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    Reply transcribe(final HttpServletRequest request) throws IOException {
        return this.service.transcribe(
            request.getInputStream().readNBytes(SpeechService.MAX_BYTES + 1)
        ).map(found -> new Reply(true, found)).orElseGet(() -> new Reply(false, null));
    }

    /**
     * Odpowiedź JSON {@code SpeechTranscription}.
     *
     * @param speechDetected Czy w nagraniu wykryto mowę
     * @param text Rozpoznany tekst albo {@code null} przy braku mowy
     * @since 0.1.0
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Reply(boolean speechDetected, @Nullable String text) {
    }
}
