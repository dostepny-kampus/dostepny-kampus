/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Wybór budynku w arkuszu „Który budynek?” w szerokim oknie otwiera kartę V2 z boku w węższej szerokości, jak
 * dotknięcie konturu.
 *
 * Wymagania: N9, US2, US2.8
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-xhdpi")
class ChoiceSideCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = TwoBuildingsApp()

    /**
     * Wiersz: okno 800 × 360 dp, dotknięcie obok konturów A-1 i A-4, „Budynek A-1” w „Który budynek?” → karta A-1
     * z boku, uchwyt „Szerokość karty, wąska”.
     *
     * Wymagania: N9, US2.8
     */
    @Test
    fun opensNarrowCardFromChoice() {
        startApp()
        compose.runOnUiThread { app.onBuildings(listOf("A-1", "A-4")) }
        compose.waitForIdle()
        compose.onNodeWithText("Który budynek?").assertExists("arkusz wyboru budynku")

        compose.onNodeWithContentDescription("Budynek A-1").performClick()
        compose.waitUntil("karta A-1 z boku", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(widthHandle()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()

        compose.onNodeWithText("Który budynek?").assertDoesNotExist()
        compose
            .onNode(widthHandle())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "wąska"))
    }

    /**
     * Wiersz: okno 800 × 360 dp, karta A-1 z boku, dotknięcie obok konturów A-1 i A-4, „Budynek A-4” → karta A-4
     * z boku, uchwyt „Szerokość karty, wąska”.
     *
     * Wymagania: N9, US2.8
     */
    @Test
    fun opensNarrowCardFromChoiceOverCard() {
        startApp()
        compose.runOnUiThread { app.onBuildings(listOf("A-1")) }
        compose.waitUntil("karta A-1 z boku", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(widthHandle()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        compose.runOnUiThread { app.onBuildings(listOf("A-1", "A-4")) }
        compose.waitForIdle()
        compose.onNodeWithText("Który budynek?").assertExists("arkusz wyboru budynku nad kartą A-1")

        compose.onNodeWithContentDescription("Budynek A-4").performClick()
        compose.waitUntil("karta A-4 z boku", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(widthHandle()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()

        compose.onNodeWithText("Który budynek?").assertDoesNotExist()
        compose
            .onNode(widthHandle())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "wąska"))
    }

    private fun widthHandle(): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Szerokość karty"))

    private fun startApp() {
        compose.setContent { app.Content() }
        compose.waitUntil("widok mapy gotowy", timeoutMillis = WAIT_MS) { app.isMapReady() }
        compose.waitForIdle()
    }

    private companion object {
        const val WAIT_MS = 5_000L
    }
}
