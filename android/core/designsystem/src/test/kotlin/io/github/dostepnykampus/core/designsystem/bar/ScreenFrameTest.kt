/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.bar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.layout.CardGrid
import io.github.dostepnykampus.core.designsystem.status.LoadingMessage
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

    /** Lista kart w oknie 800 × 360 dp: karty w dwóch kolumnach na szerokość okna, nie w kolumnie czytania. */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun spreadsCardsInWideWindow() {
        compose.setContent {
            DostepnyKampusTheme {
                CardListScreenFrame(title = TITLE, onBack = {}) {
                    CardGrid {
                        items(2) { Box(Modifier.fillMaxWidth().height(48.dp).testTag("$CARD$it")) }
                    }
                }
            }
        }
        val first = compose.onNodeWithTag("${CARD}0").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithTag("${CARD}1").getUnclippedBoundsInRoot()
        assertTrue("druga karta obok pierwszej: $first, $second", second.left >= first.right)
    }

    /** Komunikat wczytywania w ramce listy kart w oknie 840 dp: wiersz nie dłuższy niż kolumna czytania. */
    @Test
    @Config(qualifiers = "w840dp-h800dp")
    fun keepsMessageLineInCardList() {
        compose.setContent {
            DostepnyKampusTheme {
                CardListScreenFrame(title = TITLE, onBack = {}) { LoadingMessage(LONG_TEXT) }
            }
        }
        val text = compose.onNodeWithText(LONG_TEXT).getUnclippedBoundsInRoot()
        assertTrue("wiersz w 35 em: $text", text.right - text.left <= READING_LINE)
    }

    /**
     * Ekran listy w oknie 800 × 360 dp przy czcionce 200%: po przewinięciu listy nagłówek schodzi z ekranu, a lista
     *   zaczyna się w górnych 25% wysokości okna.
     */
    @Test
    @Config(qualifiers = "w800dp-h360dp", fontScale = 2f)
    fun freesListHeightInLowWindow() {
        showList()
        compose.onNodeWithTag(LIST).performTouchInput { swipeUp() }
        compose.waitForIdle()

        compose.onNodeWithText(TITLE).assertIsNotDisplayed()
        val list = compose.onNodeWithTag(LIST).getUnclippedBoundsInRoot()
        assertTrue("lista od górnych 25% okna: $list", list.top <= LOW_WINDOW * BUDGET)
    }

    /** Ekran listy w oknie 360 × 800 dp przy czcionce 200%: nagłówek stoi przypięty w budżecie 25% wysokości okna. */
    @Test
    @Config(fontScale = 2f)
    fun keepsListHeaderInBudget() {
        showList()
        compose.onNodeWithTag(LIST).performTouchInput { swipeUp() }
        compose.waitForIdle()

        val title = compose.onNodeWithText(TITLE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("nagłówek w 25% okna: $title", title.bottom <= TALL_WINDOW * BUDGET)
    }

    /** Ekran listy w oknie 800 × 360 dp: przewinięcie w dół chowa nagłówek, a przewinięcie w górę go przywraca. */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun hidesListHeaderInLowWindow() {
        showList()
        checkHeaderHidesAndReturns { compose.onNodeWithTag(LIST) }
    }

    /** Ekran formularza w oknie 800 × 360 dp: przewinięcie w dół chowa nagłówek, a w górę go przywraca. */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun hidesFormHeaderInLowWindow() {
        showForm()
        checkHeaderHidesAndReturns { compose.onRoot() }
    }

    /** Ekran formularza w oknie 800 × 360 dp: pas 72 dp mieści się sam w 25% wysokości okna i stoi przypięty. */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun pinsFormActionsInLowWindow() {
        showForm()
        val before = compose.onNodeWithTag(ACTIONS).assertIsDisplayed().getUnclippedBoundsInRoot()
        compose.onRoot().performTouchInput { swipeUp(startY = centerY, endY = top) }
        compose.waitForIdle()

        assertEquals("pas przypięty", before, compose.onNodeWithTag(ACTIONS).getUnclippedBoundsInRoot())
    }

    /** Ekran formularza w oknie 360 × 800 dp: po przewinięciu nagłówek stoi przypięty. */
    @Test
    fun keepsFormHeaderInTallWindow() {
        showForm()
        val before = compose.onNodeWithText(TITLE).getUnclippedBoundsInRoot()
        compose.onRoot().performTouchInput { swipeUp(startY = centerY, endY = top) }
        compose.waitForIdle()

        assertEquals("nagłówek przypięty", before, compose.onNodeWithText(TITLE).getUnclippedBoundsInRoot())
    }

    private fun checkHeaderHidesAndReturns(content: () -> SemanticsNodeInteraction) {
        val title = compose.onNodeWithText(TITLE).assertIsDisplayed().getUnclippedBoundsInRoot()
        content().performTouchInput { swipeUp(startY = centerY, endY = top) }
        compose.waitForIdle()
        compose.onNodeWithText(TITLE).assertIsNotDisplayed()

        content().performTouchInput { swipeDown(startY = centerY, endY = bottom) }
        compose.waitForIdle()
        assertEquals("nagłówek wraca", title, compose.onNodeWithText(TITLE).getUnclippedBoundsInRoot())
    }

    private fun showForm() {
        compose.setContent {
            DostepnyKampusTheme {
                ActionScreenFrame(
                    title = TITLE,
                    onBack = {},
                    actions = { Box(Modifier.fillMaxWidth().height(72.dp).testTag(ACTIONS)) },
                ) {
                    repeat(ROWS) { Text("$CONTENT $it", Modifier.height(48.dp)) }
                }
            }
        }
    }

    private fun showList() {
        compose.setContent {
            DostepnyKampusTheme {
                ListScreenFrame(title = TITLE, onBack = {}) {
                    LazyColumn(Modifier.testTag(LIST)) { items(ROWS) { Text("$CONTENT $it", Modifier.height(48.dp)) } }
                }
            }
        }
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
        const val LIST = "lista"
        const val ACTIONS = "czynności"
        const val ROWS = 40
        const val CARD = "karta"
        const val LONG_TEXT =
            "Wczytujemy budynki, piętra i znaczniki obejrzenia z serwera; to może chwilę potrwać przy słabym zasięgu."
        const val BUDGET = 0.25f
        val LOW_WINDOW = 360.dp
        val TALL_WINDOW = 800.dp
        val READING_LINE = 560.dp
    }
}
