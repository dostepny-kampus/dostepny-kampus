/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.web;

/**
 * Typowana odpowiedź HTTP punktu {@code POST /speech/transcriptions}.
 *
 * @since 0.1.0
 */
public sealed interface TranscriptionResponse
    permits TranscriptionResponse.Recognized, TranscriptionResponse.Silent {

    /**
     * Odpowiedź z rozpoznaną wypowiedzią.
     *
     * @param speechDetected Zawsze {@code true}
     * @param text Rozpoznany tekst w języku polskim
     * @since 0.1.0
     */
    record Recognized(boolean speechDetected, String text) implements TranscriptionResponse {

        /**
         * Tworzy odpowiedź z rozpoznanym tekstem.
         *
         * @param text Rozpoznany tekst
         * @return Odpowiedź ze znacznikiem {@code speechDetected = true}
         */
        static Recognized of(final String text) {
            return new Recognized(true, text);
        }
    }

    /**
     * Odpowiedź przy nagraniu bez wykrytej mowy.
     *
     * @param speechDetected Zawsze {@code false}
     * @since 0.1.0
     */
    record Silent(boolean speechDetected) implements TranscriptionResponse {

        /**
         * Tworzy odpowiedź dla nagrania bez mowy.
         *
         * @return Odpowiedź ze znacznikiem {@code speechDetected = false}
         */
        static Silent of() {
            return new Silent(false);
        }
    }
}
