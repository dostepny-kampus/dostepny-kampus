/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.marking

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ramka zdjęcia w formularzu i w karcie ma tę samą wysokość. Wymagania: US7.1, US1.5, NFR-12 */
class PhotoFrameTest {
    @Test
    fun keepsRatioOnNarrowWidth() {
        assertEquals(
            "Ramka 240 dp szerokości ma 180 dp wysokości",
            180.dp,
            frameHeightFor(maxWidth = 240.dp, windowHeight = 800.dp),
        )
    }

    @Test
    fun capsFrameAtTwoHundredFortyDp() {
        assertEquals(
            "Szeroka ramka nie przekracza 240 dp",
            240.dp,
            frameHeightFor(maxWidth = 360.dp, windowHeight = 800.dp),
        )
    }

    @Test
    fun limitsFrameToFortyPercent() {
        assertEquals(
            "Ramka nie przekracza 40% okna",
            160.dp,
            frameHeightFor(maxWidth = 360.dp, windowHeight = 400.dp),
        )
    }
}
