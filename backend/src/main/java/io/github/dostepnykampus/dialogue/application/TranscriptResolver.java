/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import io.github.dostepnykampus.shared.error.ServiceUnavailable;
import io.github.dostepnykampus.speech.api.AsrOutcome;
import io.github.dostepnykampus.speech.api.SpeechRecognition;
import org.springframework.stereotype.Component;

/**
 * Zamienia wejście tekstowe albo nagranie WAV na parę tekst i pewność rozpoznania.
 *
 * <p>Wymagania: US4.2, NFR-57</p>
 *
 * @since 0.1.0
 */
@Component
final class TranscriptResolver {

    /** Kontrakt rozpoznawania mowy modułu speech. */
    private final SpeechRecognition speech;

    /**
     * Tworzy resolver transkrypcji dla wejścia głosowego i tekstowego.
     *
     * @param speech Kontrakt rozpoznawania mowy
     */
    TranscriptResolver(final SpeechRecognition speech) {
        this.speech = speech;
    }

    /**
     * Rozwiązuje treść wypowiedzi i jej pewność z tekstu albo nagrania WAV.
     *
     * @param source Tekst albo nagranie WAV użytkownika
     * @return Rozpoznana treść z pewnością z przedziału 0..1
     */
    Resolved resolve(final TurnSource source) {
        final Resolved result;
        if (source instanceof TurnSource.Text txt) {
            result = new Resolved(txt.text(), 1.0d);
        } else {
            result = this.fromAudio(((TurnSource.Audio) source).wav());
        }
        return result;
    }

    private Resolved fromAudio(final byte[] wav) {
        final AsrOutcome outcome = this.speech.recognize(wav);
        final Resolved result;
        if (outcome instanceof AsrOutcome.Transcribed ok) {
            result = new Resolved(ok.text(), ok.confidence());
        } else if (outcome instanceof AsrOutcome.Silence) {
            result = new Resolved("", 0.0d);
        } else {
            throw new ServiceUnavailable(((AsrOutcome.Unavailable) outcome).reason());
        }
        return result;
    }

    /**
     * Rozpoznana treść wypowiedzi z pewnością ASR (1,0 dla wpisu tekstowego).
     *
     * @param text Tekst wypowiedzi albo pusty napis przy ciszy
     * @param confidence Pewność rozpoznania w przedziale 0..1
     * @since 0.1.0
     */
    record Resolved(String text, double confidence) {
    }
}
