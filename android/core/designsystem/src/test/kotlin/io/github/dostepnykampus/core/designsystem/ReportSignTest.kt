/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem

import androidx.compose.ui.graphics.toArgb
import io.github.dostepnykampus.core.designsystem.map.mapReportSignImage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/**
 * Znak „zgłoszenie do sprawdzenia” na mapie R1: kartka 31 × 44 dp z ostrzem w dół, w obu motywach arkusz `tusz`,
 * a zagięty róg, dwie kreski i obrys `papier`.
 *
 * Wymagania: US10.4, NFR-16, NFR-21
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportSignTest {
    private val themes = mapOf("jasny" to LightMapColors, "ciemny" to DarkMapColors)

    @Test
    fun hasSignSizeInDp() {
        val image = mapReportSignImage(density = DENSITY, colors = LightMapColors)
        assertEquals("szerokość", 31 * DENSITY.toInt(), image.width)
        assertEquals("wysokość", 44 * DENSITY.toInt(), image.height)
    }

    @Test
    fun colorsSheetFromTokens() {
        themes.forEach { (theme, colors) ->
            val image = mapReportSignImage(density = DENSITY, colors = colors)
            val seen = POINTS.map { (x, y) -> image.getPixel((x * DENSITY).toInt(), (y * DENSITY).toInt()) }
            val expected = listOf(colors.tusz, colors.papier, colors.papier, colors.papier, colors.tusz)
            assertEquals("$theme: arkusz, kreska, róg, obrys, ostrze", expected.map { it.toArgb() }, seen)
        }
    }

    @Test
    fun leavesOutsideTransparent() {
        val image = mapReportSignImage(density = DENSITY, colors = LightMapColors)
        assertEquals("obok ostrza", 0, image.getPixel((2 * DENSITY).toInt(), (40 * DENSITY).toInt()))
    }

    private companion object {
        const val DENSITY = 8f
        val POINTS = listOf(5f to 30f, 15f to 19f, 27f to 5f, 15.5f to 0.5f, 15.5f to 38f)
    }
}
