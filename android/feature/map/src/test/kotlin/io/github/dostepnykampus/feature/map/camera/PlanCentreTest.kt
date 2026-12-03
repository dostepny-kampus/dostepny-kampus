/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.edges
import io.github.dostepnykampus.core.map.camera.shiftedEast
import io.github.dostepnykampus.feature.map.CampusMapScreen
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.testMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val Card = 280.dp

private const val SHIFT_DP = 120.0

private const val SAME_DEGREES = 1e-7

/**
 * Plan pięter dostaje widok mapy jako punkt na środku części odkrytej nad kartą V2, także po geście osoby przy
 * otwartej karcie. Prawdziwe dane PWr, prawdziwy sterownik kamery, udawana mapa.
 *
 * Wymagania: US16.1, NFR-56
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class PlanCentreTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * Wiersz: karta V2 A-1, osoba przesuwa mapę gestem → plan dostaje punkt na środku części mapy nad kartą
     * z obrazu po geście. Wymagania: US16.1, NFR-56
     */
    @Test
    fun reportsCentreAfterCardGesture() {
        val camera = RecordedCamera()
        val reported = mutableListOf<MapCamera>()
        val model = testMapViewModel(pwrBuildings())
        compose.setContent {
            DostepnyKampusTheme {
                val state by model.uiState.collectAsState()
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    focus = MapFocus.Building(symbol = "A-1"),
                    contentPadding = PaddingValues(bottom = Card),
                    mapView = camera.view,
                    onCamera = { reported += it },
                )
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }
        compose.waitForIdle()

        val moved = requireNotNull(camera.picture).shiftedEast(SHIFT_DP)
        compose.runOnIdle { camera.gesture(moved) }
        compose.waitForIdle()

        val centre = camera.edges.focusOf(moved).center
        val shown = reported.last().center
        assertEquals("szerokość środka części nad kartą", centre.latitude, shown.latitude, SAME_DEGREES)
        assertEquals("długość środka części nad kartą", centre.longitude, shown.longitude, SAME_DEGREES)
    }
}
