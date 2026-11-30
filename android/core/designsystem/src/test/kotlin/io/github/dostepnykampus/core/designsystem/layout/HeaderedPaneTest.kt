/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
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

private const val ACTIONS = "czynności"

/**
 * Nagłówek nad przewijaną treścią chowany przy przewijaniu w niskim oknie i pas czynności w budżecie wysokości.
 *
 * Wymagania: NFR-52, NFR-22
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp")
class HeaderedPaneTest {
    @get:Rule
    val compose = createComposeRule()

    /** Wiersz: okno 800 × 360 dp, przewinięcie treści w dół chowa nagłówek, a w górę go przywraca. */
    @Test
    fun hidesHeaderInLowWindow() {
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

    /** Okno 800 × 360 dp: pas 72 dp mieści się sam w 25% wysokości okna, więc stoi przypięty pod treścią. */
    @Test
    fun pinsActionsAloneInLowWindow() {
        show(actionsHeight = 72.dp)
        val before = compose.onNodeWithTag(ACTIONS).assertIsDisplayed().getBoundsInRoot()
        compose.onNodeWithTag(CONTENT).performTouchInput { swipeUp(startY = centerY, endY = top) }
        compose.waitForIdle()

        assertEquals("pas przypięty", before, compose.onNodeWithTag(ACTIONS).getBoundsInRoot())
        assertEquals("pas przy dolnej krawędzi", 360f, before.bottom.value, 1f)
    }

    /** Okno 800 × 360 dp: pas 120 dp nie mieści się w 25% wysokości okna, więc stoi na początku treści. */
    @Test
    fun movesTallActionsIntoContent() {
        show(actionsHeight = 120.dp)
        val actions = compose.onNodeWithTag(ACTIONS).getBoundsInRoot()
        val firstRow = compose.onNodeWithText("Wiersz 0").getBoundsInRoot()

        assertEquals("pas tuż przed pierwszym wierszem", actions.bottom.value, firstRow.top.value, 1f)
    }

    /** Okno 360 × 800 dp: nagłówek 80 dp i pas 72 dp mieszczą się razem w 25% wysokości okna. */
    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun pinsActionsUnderTallHeader() {
        show(actionsHeight = 72.dp)
        val before = compose.onNodeWithTag(ACTIONS).getBoundsInRoot()
        compose.onNodeWithTag(CONTENT).performTouchInput { swipeUp(startY = centerY, endY = top) }
        compose.waitForIdle()

        assertEquals("pas przypięty", before, compose.onNodeWithTag(ACTIONS).getBoundsInRoot())
    }

    /** Okno 360 × 800 dp: nagłówek 80 dp i pas 160 dp nie mieszczą się razem w 25%, więc pas stoi w treści. */
    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun countsHeaderInTallWindow() {
        show(actionsHeight = 160.dp)
        val actions = compose.onNodeWithTag(ACTIONS).getBoundsInRoot()
        val firstRow = compose.onNodeWithText("Wiersz 0").getBoundsInRoot()

        assertEquals("pas tuż przed pierwszym wierszem", actions.bottom.value, firstRow.top.value, 1f)
        assertTrue("nagłówek przypięty", headerHeight() > 0f)
    }

    private fun headerHeight(): Float {
        val bounds = compose.onNodeWithText(HEADER, useUnmergedTree = true).getBoundsInRoot()
        return (bounds.bottom - bounds.top.coerceAtLeast(0.dp)).value.coerceAtLeast(0f)
    }

    private fun show(actionsHeight: Dp? = null) {
        compose.setContent {
            HeaderedPane(
                header = { Text(HEADER, Modifier.height(80.dp)) },
                modifier = Modifier.fillMaxSize(),
                actions = actionsHeight?.let { height -> { ActionsBox(height) } },
            ) {
                val pane = this
                Column(Modifier.weight(1f).testTag(CONTENT).verticalScroll(rememberScrollState())) {
                    pane.UnpinnedActions()
                    repeat(times = 40) { Text("Wiersz $it", Modifier.fillMaxWidth().height(48.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ActionsBox(height: Dp) {
    Box(Modifier.fillMaxWidth().height(height).testTag(ACTIONS))
}
