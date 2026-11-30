/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val HEADER = "Nagłówek"

private const val CONTENT = "treść"

/** Nagłówek nad przewijaną treścią chowany przy przewijaniu w niskim oknie. Wymagania: NFR-52, NFR-22 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp")
class HidingHeaderTest {
    @get:Rule
    val compose = createComposeRule()

    /** Wiersz: okno 800 × 360 dp, przewinięcie treści w dół chowa nagłówek, a w górę go przywraca. */
    @Test
    fun hidesHeaderOnScrollInLowWindow() {
        show()
        val before = headerHeight()
        compose.onNodeWithTag(CONTENT).performTouchInput { swipeUp() }
        compose.waitForIdle()

        assertEquals("nagłówek schowany po przewinięciu w dół", 0f, headerHeight(), 1f)
        compose.onNodeWithTag(CONTENT).performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals("nagłówek wraca po przewinięciu w górę", before, headerHeight(), 1f)
    }

    /** Wiersz: okno 360 × 800 dp, przewinięcie treści w dół zostawia nagłówek przypięty. */
    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun keepsHeaderInTallWindow() {
        show()
        val before = headerHeight()
        compose.onNodeWithTag(CONTENT).performTouchInput { swipeUp() }
        compose.waitForIdle()

        assertTrue("nagłówek przypięty: $before", before > 0f)
        assertEquals("nagłówek bez zmian", before, headerHeight(), 1f)
    }

    private fun headerHeight(): Float {
        val bounds = compose.onNodeWithText(HEADER, useUnmergedTree = true).getBoundsInRoot()
        return (bounds.bottom - bounds.top.coerceAtLeast(0.dp)).value.coerceAtLeast(0f)
    }

    private fun show() {
        compose.setContent {
            HidingHeader(header = { Text(HEADER, Modifier.height(80.dp)) }) {
                Column(Modifier.testTag(CONTENT).verticalScroll(rememberScrollState())) {
                    repeat(times = 40) { Text("Wiersz $it", Modifier.fillMaxWidth().height(48.dp)) }
                }
            }
        }
    }
}
