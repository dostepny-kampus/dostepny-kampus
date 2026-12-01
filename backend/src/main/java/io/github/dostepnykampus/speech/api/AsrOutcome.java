/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.api;

/**
 * Zamknięty wynik rozpoznania mowy z nagrania WAV bez wartości pustych.
 *
 * <p>Wymagania: US4, BR-8, NFR-57</p>
 *
 * @since 0.1.0
 */
public sealed interface AsrOutcome
    permits AsrOutcome.Transcribed, AsrOutcome.Silence, AsrOutcome.Unavailable {

    /**
     * Rozpoznana wypowiedź wraz z miarą pewności i prawdopodobieństwem ciszy.
     *
     * @param text Rozpoznany, niepusty tekst w języku polskim
     * @param confidence Pewność transkrypcji z przedziału {@code [0, 1]}
     * @param noSpeechProb Prawdopodobieństwo braku mowy z przedziału {@code [0, 1]}
     * @since 0.1.0
     */
    record Transcribed(String text, double confidence, double noSpeechProb)
        implements AsrOutcome {

        /**
         * Tworzy wynik rozpoznanej mowy po sprawdzeniu tekstu.
         *
         * @param text Rozpoznany tekst
         * @param confidence Pewność transkrypcji
         * @param noSpeechProb Prawdopodobieństwo ciszy
         */
        public Transcribed {
            if (text.isBlank()) {
                throw new IllegalArgumentException("Rozpoznany tekst nie może być pusty");
            }
        }
    }

    /**
     * Nagranie bez rozpoznawalnej mowy.
     *
     * @since 0.1.0
     */
    record Silence() implements AsrOutcome {
    }

    /**
     * Usługa rozpoznawania mowy nie zwróciła wyniku.
     *
     * @param reason Bezpieczny komunikat przyczyny dla klienta
     * @since 0.1.0
     */
    record Unavailable(String reason) implements AsrOutcome {
    }
}
