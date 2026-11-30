/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.navigation

import kotlinx.serialization.Serializable

/**
 * Werdykt ze sprawdzenia zgłoszenia na R2, z którym osoba wraca do R1.
 *
 * Wymagania: US10, UC14
 */
@Serializable
enum class ReviewDecision {
    /** Zgłoszenie przyjęte. */
    ACCEPTED,

    /** Zgłoszenie odrzucone. */
    REJECTED,
}
