/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.choice

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
 * Karta wyboru: TalkBack czyta ją jako przycisk opcji ze stanem, a dotknięcie całej karty wybiera opcję. Tytuł
 * opcji ma styl `titleMedium`.
 *
 * Wymagania: NFR-17, NFR-18, NFR-20
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class ChoiceOptionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun readsAsRadioOption() {
        compose.setContent {
            DostepnyKampusTheme {
                ChoiceOption(isChosen = true, onChoose = {}) { Text(TITLE) }
            }
        }
        compose
            .onNode(option())
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
    }

    @Test
    fun choosesOnTap() {
        var chosen = 0
        compose.setContent {
            DostepnyKampusTheme {
                ChoiceOption(isChosen = false, onChoose = { chosen++ }) { Text(TITLE) }
            }
        }
        compose.onNode(option()).assertIsNotSelected().performClick()
        assertEquals("dotknięcie karty wybiera opcję raz", 1, chosen)
    }

    /** Tytuł opcji ma styl `titleMedium` nadany przez kartę, a ekran go nie ustawia. Wymagania: NFR-20, NFR-21 */
    @Test
    fun givesTitleMediumToTitle() {
        var expected = TextStyle.Default
        compose.setContent {
            DostepnyKampusTheme {
                expected = MaterialTheme.typography.titleMedium
                ChoiceOption(isChosen = false, onChoose = {}) { Text(TITLE) }
            }
        }
        val style = styleOf(TITLE)
        assertEquals("rozmiar titleMedium", expected.fontSize, style.fontSize)
        assertEquals("waga titleMedium", expected.fontWeight, style.fontWeight)
    }

    private fun styleOf(text: String): TextStyle {
        val layouts = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single().layoutInput.style
    }

    private fun option() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and hasText(TITLE)

    private companion object {
        const val TITLE = "CSV"
    }
}
