/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.map.camera.edges
import io.github.dostepnykampus.feature.map.CampusMapScreen
import io.github.dostepnykampus.feature.map.CampusMapUiState
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SAME_DEGREES = 1e-7

/**
 * Polecenie „Pokaż budynek na mapie” stawia punkt podpisu budynku na środku części mapy pod paskiem wyszukiwania,
 * także gdy pasek dostaje wysokość dopiero po pierwszej klatce mapy. Prawdziwe dane PWr, prawdziwy sterownik kamery,
 * udawana mapa.
 *
 * Wymagania: US3.3, NFR-56
 */
@RunWith(RobolectricTestRunner::class)
class ShowBuildingCameraTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * Wiersz: V1 z danymi mapy gotowymi przed pierwszą klatką, „Pokaż budynek na mapie” dla A-4 bez karty → punkt
     * podpisu A-4 na środku części mapy pod paskiem wyszukiwania. Wymagania: US3.3, NFR-56
     */
    @Test
    fun centresLabelUnderSearchBar() {
        val camera = RecordedCamera()
        val catalog = runBlocking { pwrBuildings().catalog() }
        val state = CampusMapUiState(catalog = catalog, mapData = campusMapData(catalog))
        compose.setContent {
            DostepnyKampusTheme {
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    focus = MapFocus.Building("A-4", command = 1L),
                    mapView = camera.view,
                )
            }
        }
        compose.waitForIdle()

        val label = requireNotNull(state.mapData?.run { labelPointsBySymbol["A-4"] })
        val shown = camera.edges.focusOf(requireNotNull(camera.picture)).center
        assertTrue("Pasek wyszukiwania nie zasłania góry mapy: ${camera.edges.topDp}", camera.edges.topDp > 0)
        assertEquals("Szerokość punktu na środku części odkrytej", label.latitude, shown.latitude, SAME_DEGREES)
        assertEquals("Długość punktu na środku części odkrytej", label.longitude, shown.longitude, SAME_DEGREES)
    }
}
