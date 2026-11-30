/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Kolumna treści.
 *
 * Wymagania: NFR-51
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w840dp-h800dp")
class ReadableWidthTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(): DpRect {
        compose.setContent { Box(Modifier.readableWidth()) { Box(Modifier.fillMaxSize().testTag("column")) } }
        return compose.onNodeWithTag("column").getUnclippedBoundsInRoot()
    }

    private fun check(width: Float, left: Float) {
        val bounds = show()
        assertEquals("Reading column width", width, (bounds.right - bounds.left).value, 1f)
        assertEquals("Centered column position", left, bounds.left.value, 1f)
    }

    @Test
    fun centersWideContent() {
        check(width = 560f, left = 140f)
    }

    /** Czcionka 200%: kolumna ma tyle samo znaków co przy zwykłej, więc w oknie 840 dp zajmuje całą szerokość. */
    @Test
    @Config(fontScale = 2f)
    fun widensWithLargeFont() {
        check(width = 840f, left = 0f)
    }

    /** Czcionka 130%: kolumna rośnie z tekstem, ale nadal stoi pośrodku z marginesami. */
    @Test
    @Config(fontScale = 1.3f)
    fun growsWithFontScale() {
        val bounds = show()
        val width = (bounds.right - bounds.left).value
        assertTrue("kolumna szersza niż 560 dp i węższa niż okno: $width", width > 560f && width < 840f)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun keepsNarrowContentFullWidth() {
        check(width = 360f, left = 0f)
    }

    @Test
    @Config(qualifiers = "w600dp-h800dp")
    fun constrainsAtWideBreakpoint() {
        check(width = 560f, left = 20f)
    }
}
