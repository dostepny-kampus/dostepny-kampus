/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

/**
 * Grupa barier rozpoznana w wypowiedzi zgodnie ze słownikiem OpenAPI.
 *
 * <p>Wymagania: US4.3</p>
 *
 * @since 0.1.0
 */
public enum BarrierGroupTag {

    /** Wejście i drzwi ({@code ENTRANCE_AND_DOORS}). */
    ENTRANCE,

    /** Komunikacja pionowa ({@code VERTICAL_CIRCULATION}). */
    VERTICAL,

    /** Komunikacja pozioma ({@code HORIZONTAL_CIRCULATION}). */
    HORIZONTAL,

    /** Toalety ({@code TOILETS}). */
    TOILETS,

    /** Orientacja i informacja ({@code ORIENTATION_AND_INFORMATION}). */
    ORIENTATION,

    /** Inna bariera ({@code OTHER}). */
    OTHER
}
