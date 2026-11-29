/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.grounds

import android.net.ConnectivityManager
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.dostepnykampus.app.AppShell
import io.github.dostepnykampus.app.MapTab
import io.github.dostepnykampus.app.TestAppScreen
import io.github.dostepnykampus.app.TestRoles
import io.github.dostepnykampus.app.appMapViewModel
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.campus.CampusMapData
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
 * Przeglądanie mapy i wyszukiwanie budynku przez Gościa niezalogowanego po pominięciu pierwszej instrukcji.
 *
 * Wymagania: US1.2
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class GuestMapSearchTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var mapData: CampusMapData? = null
    private val fakeMap =
        CampusMapView { shown, _, _, _, _, _, _, _, modifier: Modifier ->
            mapData = shown
            Box(modifier.testTag(MAP_TAG))
        }

    @Before
    fun goOnline() {
        val connectivity = compose.activity.getSystemService(ConnectivityManager::class.java)
        val capabilities = ShadowNetworkCapabilities.newInstance()
        listOf(NET_CAPABILITY_INTERNET, NET_CAPABILITY_VALIDATED).forEach(shadowOf(capabilities)::addCapability)
        shadowOf(connectivity).setNetworkCapabilities(connectivity.activeNetwork, capabilities)
    }

    /**
     * Gość po starcie pomija instrukcję, widzi mapę z konturami i wynik „A-1” bez prośby o logowanie.
     * Scenariusz: przegladanie-mapy.feature: Mapa i wyszukiwanie działają bez logowania
     *
     * Wymagania: US1.2
     */
    @Test
    fun browsesAndSearchesAsGuest() {
        val mapModel = compose.activity.appMapViewModel()
        var helpLeft = 0
        compose.setContent {
            DostepnyKampusTheme {
                AppShell(firstLaunch = true, roles = TestRoles(), onFirstHelpLeft = { helpLeft++ }) {
                    TestAppScreen(route = it, mapViewModel = mapModel, mapView = fakeMap)
                }
            }
        }
        compose.onNodeWithText("Jak korzystać z\u00A0aplikacji").assertExists("instrukcja startowa")
        compose.onNodeWithText("Pomiń instrukcję").performClick()
        compose.waitUntil("dane mapy kampusu po pominięciu instrukcji", timeoutMillis = DATA_TIMEOUT) {
            mapData != null
        }
        compose.waitForIdle()
        assertEquals("opuszczenie pierwszej instrukcji", 1, helpLeft)
        compose.onNode(hasSetTextAction()).performTextInput("A-1")
        compose.waitUntil("wynik A-1 pod polem wyszukiwania", timeoutMillis = DATA_TIMEOUT) {
            compose.onAllNodes(hasContentDescription(RESULT_DESC)).fetchSemanticsNodes().isNotEmpty()
        }
        assertMapAndResultWithoutSignIn()
    }

    private fun assertMapAndResultWithoutSignIn() {
        compose.onNode(MapTab).assertIsSelected()
        compose.onNodeWithTag(MAP_TAG).assertIsDisplayed()
        val outlines = mapData?.outlinesBySymbol.orEmpty()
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
        const val DATA_TIMEOUT = 10_000L
        const val RESULT_DESC = "A-1, Budynek główny"
        val LOGIN_TEXTS =
            listOf(
                "Aby zgłosić barierę, potrzebne jest konto.",
                "Zaloguj się",
                "Załóż konto",
                "Nie teraz",
            )
    }
}
