/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.dostepnykampus.core.map.camera.MapMotion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val MOVE_MILLIS = 400L
private const val FRAME_TOLERANCE = 0.06f

/** Karta i pasek jadą za ruchem kamery w tym samym czasie i po tej samej krzywej co mapa w MapLibre. */
@RunWith(RobolectricTestRunner::class)
class MapMotionTest {
    @get:Rule
    val compose = createComposeRule()

    /**
     * Wiersz: przesunięcie mapy 400 ms: w połowie czasu karta przebyła tyle drogi, ile krzywa MapLibre
     * cubic-bezier(0; 0; 0,25; 1), a na końcu stoi u celu razem z mapą. Wymagania: NFR-56
     */
    @Test
    fun slidesOnMapCurve() {
        val motion = MapMotion()
        val card = Animatable(0f)
        compose.mainClock.autoAdvance = false
        motion.start(MOVE_MILLIS)
        compose.setContent {
            LaunchedEffect(Unit) { motion.slide(value = card, target = 1f, after = 0, fallback = snap()) }
        }

        compose.mainClock.advanceTimeBy(MOVE_MILLIS / 2)
        val half = MapMotion.Easing.transform(fraction = 0.5f)
        assertEquals("Karta w połowie ruchu mapy", half, card.value, FRAME_TOLERANCE)

        compose.mainClock.advanceTimeBy(MOVE_MILLIS)
        assertEquals("Karta u celu po ruchu mapy", 1f, card.value, 0f)
    }
}
