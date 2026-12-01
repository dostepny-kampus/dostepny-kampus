/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.domain;

import java.util.Optional;

/** Port usługi rozpoznawania mowy z nagrania WAV w pamięci. @since 0.1.0 */
public interface SpeechEngine {

    /**
     * Rozpoznaje mowę w języku polskim z nagrania WAV.
     * @param wav Nagranie WAV w pamięci
     * @return Rozpoznany tekst albo pusty wynik przy braku mowy
     */
    Optional<String> transcribe(byte[] wav);

    /** Usługa rozpoznawania mowy nie odpowiada albo przekroczyła limit czasu. @since 0.1.0 */
    final class Unavailable extends RuntimeException {
        /**
         * Tworzy wyjątek niedostępności usługi mowy.
         * @param message Opis błędu bez treści nagrania ani transkrypcji
         * @param cause Pierwotny błąd połączenia
         */
        public Unavailable(final String message, final Throwable cause) {
            super(message, cause);
        }
    }
}
