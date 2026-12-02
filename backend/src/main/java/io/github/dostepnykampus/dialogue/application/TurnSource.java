/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

/**
 * Wejście wypowiedzi w pojedynczej turze dialogu: gotowy tekst albo nagranie WAV.
 *
 * <p>Wymagania: US4.2, NFR-57</p>
 *
 * @since 0.1.0
 */
public sealed interface TurnSource permits TurnSource.Text, TurnSource.Audio {

    /**
     * Wypowiedź wpisana tekstem lub wybrana z przycisku podpowiedzi.
     *
     * @param text Treść wypowiedzi użytkownika
     * @since 0.1.0
     */
    record Text(String text) implements TurnSource {
    }

    /**
     * Wypowiedź nagrana głosowo jako strumień PCM WAV w pamięci.
     *
     * @since 0.1.0
     */
    final class Audio implements TurnSource {

        /** Surowe bajty nagrania WAV. */
        private final byte[] bytes;

        /**
         * Tworzy źródło głosowe z obronną kopią bajtów nagrania.
         *
         * @param wav Surowe bajty nagrania WAV
         */
        public Audio(final byte[] wav) {
            this.bytes = wav.clone();
        }

        /**
         * Zwraca kopię bajtów nagrania WAV.
         *
         * @return Bajty nagrania WAV
         */
        public byte[] wav() {
            return this.bytes.clone();
        }
    }
}
