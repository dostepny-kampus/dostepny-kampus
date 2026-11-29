/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.expand

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Przycisk rozwijający: TalkBack czyta stan „zwinięte”, a po dotknięciu „rozwinięte”.
 *
 * Wymagania: NFR-18
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class ExpandStateTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun readsExpandState() {
        compose.setContent {
            DostepnyKampusTheme {
                var isExpanded by remember { mutableStateOf(false) }
                val state = expandStateDescription(isExpanded)
                Text(
                    text = LABEL,
                    modifier = Modifier.clickable { isExpanded = !isExpanded }.semantics { stateDescription = state },
                )
            }
        }
        compose.onNodeWithText(LABEL).assert(state("zwinięte")).performClick()
        compose.onNodeWithText(LABEL).assert(state("rozwinięte"))
    }

    private fun state(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    private companion object {
        const val LABEL = "Piętro 1"
    }
}
