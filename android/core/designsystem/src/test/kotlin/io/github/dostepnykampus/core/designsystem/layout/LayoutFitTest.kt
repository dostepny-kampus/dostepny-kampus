/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tryb układu: niskie okno poniżej 480 dp wysokości, duża czcionka od skali 1,5, każde połączenie osobno.
 *
 * Wymagania: NFR-20, NFR-22, NFR-52
 */
class LayoutFitTest {
    @Test
    fun picksModeAtBoundaries() {
        val modes =
            listOf(
                LayoutFit.forWindow(height = 480.dp, fontScale = 1.49f),
                LayoutFit.forWindow(height = 479.dp, fontScale = 1.49f),
                LayoutFit.forWindow(height = 480.dp, fontScale = 1.5f),
                LayoutFit.forWindow(height = 479.dp, fontScale = 2f),
            )
        val expected =
            listOf(LayoutFit.Regular, LayoutFit.ShortWindow, LayoutFit.LargeText, LayoutFit.ShortLargeText)
        assertEquals("tryby na granicach", expected, modes)
    }
}
