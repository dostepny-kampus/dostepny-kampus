/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.bar

import androidx.compose.material3.Text
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Ramki ekranu: nagłówek z tytułem i „Wstecz” nad treścią, a w szerokim oknie treść w kolumnie czytania.
 *
 * Wymagania: NFR-51, NFR-52
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class ScreenFrameTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsHeaderAboveList() {
        var backs = 0
        compose.setContent {
            DostepnyKampusTheme { ListScreenFrame(title = TITLE, onBack = { backs++ }) { Text(CONTENT) } }
        }
        checkHeaderAboveContent()
        compose.onNodeWithText(BACK).performClick()
        assertEquals("„Wstecz” woła powrót", 1, backs)
    }

    @Test
    fun showsHeaderAboveForm() {
        var backs = 0
        compose.setContent {
            DostepnyKampusTheme { ActionScreenFrame(title = TITLE, onBack = { backs++ }) { Text(CONTENT) } }
        }
        checkHeaderAboveContent()
        compose.onNodeWithText(BACK).performClick()
        assertEquals("„Wstecz” woła powrót", 1, backs)
    }

    @Test
    @Config(qualifiers = "w840dp-h800dp")
    fun keepsReadingColumnInWideWindow() {
        compose.setContent { DostepnyKampusTheme { ListScreenFrame(title = TITLE, onBack = {}) { Text(CONTENT) } } }
        val title = compose.onNodeWithText(TITLE).getUnclippedBoundsInRoot()
        assertTrue("tytuł w kolumnie czytania, nie przy lewej krawędzi okna", title.left > 100.dp)
    }

    private fun checkHeaderAboveContent() {
        compose.onNodeWithText(TITLE).assertIsDisplayed().assert(isHeading())
        val title = compose.onNodeWithText(TITLE).getUnclippedBoundsInRoot()
        val content = compose.onNodeWithText(CONTENT).getUnclippedBoundsInRoot()
        assertTrue("treść pod nagłówkiem", content.top >= title.bottom)
    }

    private companion object {
        const val TITLE = "Postęp inwentaryzacji"
        const val CONTENT = "Budynek A-1"
        const val BACK = "Wstecz"
    }
}
