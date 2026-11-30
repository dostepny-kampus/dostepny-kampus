/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * R1 Kolejka weryfikacji, bez paska nawigacji; wejście z L2 „Konto i praca” tylko dla Weryfikatora.
 *
 * Wymagania: US10.4, UC14, NFR-18
 *
 * @property decided werdykt zapisany właśnie na R2; `null` przy wejściu z L2
 */
@Serializable
data class ReviewQueueRoute(val decided: ReviewDecision? = null) : NavKey
