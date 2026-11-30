/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import io.github.dostepnykampus.app.EXPAND_HANDLE
import io.github.dostepnykampus.app.grounds.PwrMapFixture
import io.github.dostepnykampus.app.listedBuilding
import io.github.dostepnykampus.app.sheetHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lista budynków i karta budynku C-13 w powłoce aplikacji, gdy telefon nie ma jeszcze danych o barierach.
 *
 * Wymagania: US2.7
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class NoBarrierDataTest : PwrMapFixture() {
    /**
     * Lista budynków i otwarta karta C-13 bez danych o barierach nie mówią nic o barierach ani o ich braku.
     * Scenariusz: przegladanie-mapy.feature: Bez danych o barierach lista i karta budynku nic o barierach nie mówią
     *
     * Wymagania: US2.7
     */
    @Test
    fun hidesBarriersWithoutData() {
        showApp()
        compose.onNodeWithText("Pokaż listę").performClick()
        val mainArea = hasContentDescription("Kampus główny, ", substring = true)
        compose.waitUntil("lista budynków po przełączeniu z mapy", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(mainArea).fetchSemanticsNodes().isNotEmpty()
        }
        val building = listedBuilding("C-13")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(building)
        compose.waitForIdle()
        compose.onNode(building).assertIsDisplayed()
        compose.onNodeWithText(CARD_HEADER, useUnmergedTree = true).assertIsDisplayed()
        assertNoBarrierTexts()
        compose.onNode(building).performClick()
        compose.waitUntil("niska karta budynku C-13", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(sheetHandle(isExpanded = false)).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodes(hasContentDescription(CARD_HEADER)).fetchSemanticsNodes().isNotEmpty()
        }
        assertNoBarrierTexts()
        compose.onNodeWithContentDescription(EXPAND_HANDLE).performClick()
        compose.waitUntil("rozwinięta karta budynku C-13", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(sheetHandle(isExpanded = true)).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithText("Wejścia").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(CARD_HEADER).assertExists("nagłówek karty budynku C-13")
        compose.onNodeWithText("Wejścia").performScrollTo().assertIsDisplayed()
        assertNoBarrierTexts()
    }

    private fun assertNoBarrierTexts() {
        val barrierTexts =
            compose
                .onAllNodes(hasText("barier", substring = true, ignoreCase = true), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .map { node -> node.config[SemanticsProperties.Text].joinToString(separator = "") { it.text } }
        assertEquals("jedynie zakładka paska dolnego ma słowo „barier”", listOf("Zgłoś barierę"), barrierTexts)
        val barrierDesc = hasContentDescription("barier", substring = true, ignoreCase = true)
        val descriptions = compose.onAllNodes(barrierDesc, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("brak opisów dostępności o barierach", descriptions.isEmpty())
        HIDDEN_PHRASES.forEach { phrase ->
            compose.onAllNodesWithText(phrase, substring = true, ignoreCase = true).assertCountEquals(0)
        }
    }

    private companion object {
        const val WAIT_MS = 10_000L
        const val CARD_HEADER = "Budynek C-13"
        val HIDDEN_PHRASES =
            listOf(
                "Brak zgłoszonych barier",
                "Bariery w budynku",
                "Bariera pojawi się tutaj",
                "nie ma barier",
            )
    }
}
