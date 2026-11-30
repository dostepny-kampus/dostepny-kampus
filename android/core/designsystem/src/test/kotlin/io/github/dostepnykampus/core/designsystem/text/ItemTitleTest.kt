/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.text

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tytuł pozycji: widoczny, nagłówek dla TalkBack i styl `titleMedium`.
 *
 * Wymagania: NFR-18
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class ItemTitleTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun marksHeading() {
        var expected = TextStyle.Default
        compose.setContent {
            DostepnyKampusTheme {
                expected = MaterialTheme.typography.titleMedium
                ItemTitle(TEXT)
            }
        }
        compose.onNodeWithText(TEXT).assertIsDisplayed().assert(isHeading())
        val layouts = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(TEXT).fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val style = layouts.single().layoutInput.style
        assertEquals("styl titleMedium", expected.fontSize, style.fontSize)
    }

    private companion object {
        const val TEXT = "A-1"
    }
}
