/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.emotion;

/**
 * Ton odpowiedzi asystenta dobierany na podstawie sygnału emocjonalnego wypowiedzi.
 *
 * <p>Wymagania: US4.2, NFR-42</p>
 *
 * @since 0.1.0
 */
public enum ResponseTone {

    /** Zwykły, rzeczowy ton odpowiedzi. */
    NEUTRAL,

    /** Spokojny ton łagodzący frustrację albo ironię. */
    CALM,

    /** Uspokajający, prowadzący krok po kroku ton przy zagubieniu lub pilnej prośbie. */
    REASSURING
}
