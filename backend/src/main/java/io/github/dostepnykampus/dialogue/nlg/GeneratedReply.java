/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlg;

/**
 * Para komunikatów generowanych dla klienta: tekst wyświetlany na ekranie oraz
 * forma znormalizowana do odczytu przez syntezator mowy (TTS).
 *
 * <p>Wymagania: US4.2, NFR-42</p>
 *
 * @param reply Zwięzły polski komunikat wyświetlany użytkownikowi
 * @param tts Tekst przygotowany do odczytu na głos przez syntezator mowy
 * @since 0.1.0
 */
public record GeneratedReply(String reply, String tts) {

    /**
     * Buduje parę tekst-mowa z jednego polskiego komunikatu przez {@link TtsTextNormalizer}.
     *
     * @param text Tekst komunikatu wyświetlany na ekranie
     */
    public GeneratedReply(final String text) {
        this(text, new TtsTextNormalizer(text).spoken());
    }
}
