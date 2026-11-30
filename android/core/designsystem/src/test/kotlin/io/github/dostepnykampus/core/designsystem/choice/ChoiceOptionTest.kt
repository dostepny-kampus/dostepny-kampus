/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.choice

import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Karta wyboru: TalkBack czyta ją jako przycisk opcji ze stanem, a dotknięcie całej karty wybiera opcję.
 *
 * Wymagania: NFR-17, NFR-18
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

    private fun option() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and hasText(TITLE)

    private companion object {
        const val TITLE = "CSV"
    }
}
