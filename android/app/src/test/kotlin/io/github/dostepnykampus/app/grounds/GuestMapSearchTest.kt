/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.grounds

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.dostepnykampus.app.MapTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Przeglądanie mapy i wyszukiwanie budynku przez Gościa niezalogowanego po pominięciu pierwszej instrukcji.
 *
 * Wymagania: US1.2
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class GuestMapSearchTest : PwrMapFixture() {
    /**
     * Gość po starcie pomija instrukcję, widzi mapę z konturami i wynik „A-1” bez prośby o logowanie.
     * Scenariusz: przegladanie-mapy.feature: Mapa i wyszukiwanie działają bez logowania
     *
     * Wymagania: US1.2
     */
    @Test
    fun browsesAndSearchesAsGuest() {
        var helpLeft = 0
        showApp(firstLaunch = true, onFirstHelpLeft = { helpLeft++ })
        compose.onNodeWithText("Jak korzystać z\u00A0aplikacji").assertExists("instrukcja startowa")
        compose.onNodeWithText("Pomiń instrukcję").performClick()
        compose.waitForIdle()
        compose.onNode(MapTab).assertIsSelected()
        assertEquals("opuszczenie pierwszej instrukcji", 1, helpLeft)
        waitForMapData()
        compose.onNode(hasSetTextAction()).performTextInput("A-1")
        compose.waitUntil("wynik A-1 pod polem wyszukiwania", timeoutMillis = RESULT_TIMEOUT) {
            compose.onAllNodes(hasContentDescription(RESULT_DESC)).fetchSemanticsNodes().isNotEmpty()
        }
        assertResultWithoutSignIn()
    }

    private fun assertResultWithoutSignIn() {
        compose.onNode(MapTab).assertIsSelected()
        compose.onNodeWithTag(MAP_TAG).assertIsDisplayed()
        val outlines = data?.outlinesBySymbol.orEmpty()
        assertTrue("mapa ma kontury budynków", outlines.isNotEmpty())
        assertTrue("mapa zawiera kontur budynku A-1", "A-1" in outlines)
        compose.onNodeWithContentDescription(RESULT_DESC).assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("Budynek główny", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Budynek A-1", useUnmergedTree = true).assertIsDisplayed()
        LOGIN_TEXTS.forEach { text ->
            compose.onAllNodesWithText(text).assertCountEquals(0)
        }
    }

    private companion object {
        const val RESULT_TIMEOUT = 10_000L
        const val RESULT_DESC = "Budynek główny, Budynek A-1"
        val LOGIN_TEXTS =
            listOf(
                "Aby zgłosić barierę, potrzebne jest konto.",
                "Zaloguj się",
                "Załóż konto",
                "Nie teraz",
            )
    }
}
