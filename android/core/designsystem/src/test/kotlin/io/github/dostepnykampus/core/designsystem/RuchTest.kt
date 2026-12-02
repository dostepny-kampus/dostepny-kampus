/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Czasy i krzywa ruchu interfejsu z Material 3 motion.
 *
 * Wymagania: NFR-15, NFR-17
 */
class RuchTest {
    /** Wiersz: przesunięcie karty, arkusza i paska trwa 300 ms po krzywej standardowej Material 3. */
    @Test
    fun slidesLikeMaterialMedium2() {
        val spec = Ruch.przesuniecie<Float>()

        assertEquals("czas przesunięcia", 300, spec.durationMillis)
        assertEquals("krzywa przesunięcia", CubicBezierEasing(a = 0.2f, b = 0f, c = 0f, d = 1f), spec.easing)
    }

    /** Wiersz: przenikanie napisu trwa 200 ms. */
    @Test
    fun fadesLikeMaterialShort4() {
        assertEquals("czas przenikania", 200, Ruch.przenikanie<Float>().durationMillis)
    }
}
