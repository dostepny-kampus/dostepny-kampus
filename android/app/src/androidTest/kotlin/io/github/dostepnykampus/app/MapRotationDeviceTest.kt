/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.dostepnykampus.app.navigation.sheet.CardWindow
import io.github.dostepnykampus.app.navigation.sheet.placement
import io.github.dostepnykampus.core.designsystem.layout.LayoutFit
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.testing.inCatalog
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val ROTATION_TIMEOUT_MS = 15_000L

/**
 * Obrót telefonu z otwartą kartą budynku zachowuje tę samą aktywność i otwartą kartę budynku. Gdy okno w poziomie
 * ma miejsce na kartę z boku mapy, zostaje też ten sam obiekt [org.maplibre.android.maps.MapView]; w węższym oknie
 * karta zajmuje cały ekran, a mapa wraca po obrocie w pion.
 *
 * Wymagania: NFR-51, NFR-53, US2.8
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class MapRotationDeviceTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    /** Obrót w poziom i z powrotem w pion zachowuje aktywność, kartę A-1 i mapę. */
    @Test
    fun keepsMapAndCardAcrossRotation() {
        compose.waitUntil(MAP_READY_TIMEOUT_MS) {
            compose.onAllNodesWithText("Pomiń instrukcję").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithText("Pomiń instrukcję").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Pomiń instrukcję").performClick()
        }
        compose.awaitReadyMap()
        val activityBefore = compose.activity
        val mapViewBefore = compose.runOnUiThread { compose.attachedMapView() }
        assertNotNull("Widok mapy jest obecny przed obrotem", mapViewBefore)

        compose.onNode(hasSetTextAction()).performTextInput("A-1")
        val result = inCatalog("A-1")
        compose.waitUntil(ROTATION_TIMEOUT_MS) { compose.nodeExists(result) }
        compose.onAllNodes(result).onFirst().performClick()
        val cardHeader = hasContentDescription("Budynek A-1", substring = true)
        compose.waitUntil(ROTATION_TIMEOUT_MS) { compose.nodeExists(cardHeader) }

        try {
            rotateTo(
                requested = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                expected = Configuration.ORIENTATION_LANDSCAPE,
            )
            assertSame("Obrót w poziom nie odtwarza MainActivity", activityBefore, compose.activity)
            val isCardBeside = compose.runOnUiThread { compose.activity.cardPlacement() } == SheetPlacement.Side
            if (isCardBeside) {
                val mapLandscape = compose.runOnUiThread { compose.attachedMapView() }
                assertSame("Obrót w poziom zachowuje ten sam MapView", mapViewBefore, mapLandscape)
            }
            compose.onNode(cardHeader).assertIsDisplayed()

            rotateTo(
                requested = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
                expected = Configuration.ORIENTATION_PORTRAIT,
            )
            assertSame("Obrót w pion nie odtwarza MainActivity", activityBefore, compose.activity)
            compose.awaitReadyMap()
            val mapPortrait = compose.runOnUiThread { compose.attachedMapView() }
            if (isCardBeside) {
                assertSame("Obrót w pion zachowuje ten sam MapView", mapViewBefore, mapPortrait)
            } else {
                assertNotNull("Po obrocie w pion mapa wraca pod kartę", mapPortrait)
            }
            compose.onNode(cardHeader).assertIsDisplayed()
        } finally {
            compose.activityRule.scenario.onActivity {
                it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    private fun Activity.cardPlacement(): SheetPlacement {
        val config = resources.configuration
        val fit = LayoutFit.forWindow(height = config.screenHeightDp.dp, fontScale = config.fontScale)
        return CardWindow(fit = fit, widthDp = config.screenWidthDp).placement
    }

    private fun rotateTo(requested: Int, expected: Int) {
        compose.activityRule.scenario.onActivity { it.requestedOrientation = requested }
        compose.waitUntil(ROTATION_TIMEOUT_MS) { compose.activity.resources.configuration.orientation == expected }
        compose.waitForIdle()
    }
}
