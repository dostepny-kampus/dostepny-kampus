/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.web;

import io.github.dostepnykampus.shared.error.ServiceUnavailable;
import io.github.dostepnykampus.shared.error.TooLargeBody;
import io.github.dostepnykampus.speech.api.AsrOutcome;
import io.github.dostepnykampus.speech.api.SpeechRecognition;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Punkt końcowy {@code POST /speech/transcriptions}.
 *
 * <p>Wymagania: US4, BR-8, NFR-34, NFR-44, NFR-57</p>
 *
 * @since 0.1.0
 */
@RestController
public final class SpeechController {

    /** Kontrakt rozpoznawania mowy. */
    private final SpeechRecognition recognition;

    /**
     * Tworzy kontroler punktu transkrypcji mowy.
     *
     * @param recognition Kontrakt rozpoznawania mowy
     */
    SpeechController(final SpeechRecognition recognition) {
        this.recognition = recognition;
    }

    @PostMapping(
        value = "/speech/transcriptions", consumes = "audio/wav",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    TranscriptionResponse transcribe(final HttpServletRequest request) throws IOException {
        final AsrOutcome outcome = this.recognition.recognize(
            SpeechController.readBounded(request.getInputStream())
        );
        final TranscriptionResponse response;
        if (outcome instanceof AsrOutcome.Transcribed ok) {
            response = TranscriptionResponse.Recognized.of(ok.text());
        } else if (outcome instanceof AsrOutcome.Silence) {
            response = TranscriptionResponse.Silent.of();
        } else {
            throw new ServiceUnavailable(((AsrOutcome.Unavailable) outcome).reason());
        }
        return response;
    }

    private static byte[] readBounded(final InputStream input) throws IOException {
        final byte[] chunk = input.readNBytes(SpeechRecognition.MAX_BYTES + 1);
        if (chunk.length > SpeechRecognition.MAX_BYTES) {
            throw new TooLargeBody("Nagranie przekracza limit 1 000 000 bajtów");
        }
        return chunk;
    }
}
