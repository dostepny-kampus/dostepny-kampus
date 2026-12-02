/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.domain;

/**
 * Port domenowy syntezy mowy (TTS) zwracający gotowe nagranie WAV z tekstu
 * przygotowanego wcześniej przez normalizator wymowy.
 *
 * <p>Wymagania: US4.2, NFR-42, NFR-57</p>
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface SpeechSynthesis {

    /**
     * Syntetyzuje polską wypowiedź do postaci binarnego nagrania WAV.
     *
     * @param text Znormalizowany tekst przygotowany dla syntezatora mowy
     * @return Bajty nagrania WAV albo pusta tablica, gdy synteza jest niedostępna
     */
    byte[] synthesize(String text);
}
