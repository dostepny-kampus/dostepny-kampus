/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import android.net.ConnectivityManager
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import io.github.dostepnykampus.app.AppShell
import io.github.dostepnykampus.app.EXPAND_HANDLE
import io.github.dostepnykampus.app.TestAppScreen
import io.github.dostepnykampus.app.TestRoles
import io.github.dostepnykampus.app.appMapViewModel
import io.github.dostepnykampus.app.sheetHandle
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

/**
 * Lista budynków i karta budynku C-13 w powłoce aplikacji, gdy telefon nie ma jeszcze danych o barierach.
 *
 * Wymagania: US2.7
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class NoBarrierDataTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val fakeMap =
        CampusMapView { _, _, _, _, _, _, _, _, modifier: Modifier ->
            Box(modifier)
        }

    @Before
    fun goOnline() {
        val connectivity = compose.activity.getSystemService(ConnectivityManager::class.java)
        val capabilities = ShadowNetworkCapabilities.newInstance()
        listOf(NET_CAPABILITY_INTERNET, NET_CAPABILITY_VALIDATED).forEach(shadowOf(capabilities)::addCapability)
        shadowOf(connectivity).setNetworkCapabilities(connectivity.activeNetwork, capabilities)
    }

    /**
     * Lista budynków i otwarta karta C-13 bez danych o barierach nie mówią nic o barierach ani o ich braku.
     * Scenariusz: przegladanie-mapy.feature: Bez danych o barierach lista i karta budynku nic o barierach nie mówią
     *
     * Wymagania: US2.7
     */
    @Test
    fun hidesBarriersWithoutData() {
        startGuestApp()
        compose.onNodeWithText("Pokaż listę").performClick()
        val mainArea = hasContentDescription("Kampus główny, ", substring = true)
        compose.waitUntil("lista budynków po przełączeniu z mapy", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(mainArea).fetchSemanticsNodes().isNotEmpty()
        }
        val building = hasContentDescription("C-13")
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

    private fun startGuestApp() {
        val mapModel = compose.activity.appMapViewModel()
        compose.setContent {
            DostepnyKampusTheme {
                AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) {
                    TestAppScreen(route = it, mapViewModel = mapModel, mapView = fakeMap)
                }
            }
        }
        compose.waitUntil("widok mapy gotowy do otwarcia listy", timeoutMillis = WAIT_MS) {
            compose.onAllNodesWithText("Pokaż listę").fetchSemanticsNodes().isNotEmpty()
        }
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
