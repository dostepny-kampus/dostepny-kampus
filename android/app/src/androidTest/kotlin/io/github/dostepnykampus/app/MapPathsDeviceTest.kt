/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.graphics.PointF
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.map.style.PATH_INSIDE_LAYER
import io.github.dostepnykampus.core.map.style.RAMP_SIGNS_LAYER
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp
import io.github.dostepnykampus.feature.map.CampusMapUiState
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.path.withPaths
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import javax.inject.Inject

/**
 * Mapa V1 na prawdziwym MapLibre przy A-1: znaki wejść, ścieżka dostosowana i pochylnia są narysowane, a legenda
 * objaśnia znaki słowem. Ścieżka i pochylnia są przykładowe, położone przy wejściu A-1 z danych PWr w pakiecie.
 *
 * Wymagania: US1.4, US2.1, NFR-21
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class MapPathsDeviceTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var catalog: BuildingCatalogRepository

    @Before
    fun injectDependencies() {
        hiltRule.inject()
    }

    /**
     * Wiersz: V1 przybliżona do wejścia A-1 → MapLibre rysuje znak wejścia w jego punkcie, ścieżkę dostosowaną
     *   w połowie odcinka i znak pochylni w jej punkcie; legenda ma słowo dla każdego z tych znaków i dla „Wejście
     *   bez danych”.
     * Scenariusz: przegladanie-mapy.feature: Mapa pokazuje wejścia i ścieżki, a legenda objaśnia znaki słowem
     *
     * Wymagania: US1.4, US2.1, NFR-21
     */
    @Test
    fun drawsSignsAndExplainsThem() {
        val entries = runBlocking { catalog.catalog() }.copy(hasServerList = true)
        val entrance = entries.entrances.first { it.buildingSymbol == BUILDING && it.isForVisitors }
        val start = entrance.location
        val end = GeoPoint(longitude = start.longitude + SPAN_DEGREES, latitude = start.latitude)
        val middle = GeoPoint(longitude = start.longitude + SPAN_DEGREES / 2, latitude = start.latitude)
        val network =
            PathNetwork(
                paths = listOf(AccessiblePath(id = "s-1", line = listOf(start, end))),
                ramps = listOf(Ramp(id = "p-1", location = end)),
            )
        val data = campusMapData(entries).withPaths(network)
        val state = CampusMapUiState(catalog = entries, mapData = data)
        composeRule.showMap(state, MapFocus.Entrance(id = entrance.id, buildingSymbol = entrance.buildingSymbol))
        val map = composeRule.awaitReadyMap()
        val signs = mapOf(ENTRANCES_LAYER to start, PATH_INSIDE_LAYER to middle, RAMP_SIGNS_LAYER to end)
        val drawn = runCatching { composeRule.waitUntil(MAP_READY_TIMEOUT_MS) { map.missing(signs).isEmpty() } }
        val where = composeRule.runOnUiThread { signs.values.map { map.pixel(it) } }
        assertTrue("MapLibre nie narysował ${map.missing(signs)} w ${map.zoom()}, punkty $where", drawn.isSuccess)
        DeviceEvidence.record("v1-entrances-paths-ramps")

        composeRule.onAllNodes(hasText(CLOSE))[0].performClick()
        composeRule.waitUntil(MAP_READY_TIMEOUT_MS) { !composeRule.nodeExists(hasText(CLOSE)) }
        composeRule.onNode(hasContentDescription(LEGEND_BUTTON)).performClick()
        composeRule.waitUntil(MAP_READY_TIMEOUT_MS) { composeRule.nodeExists(hasText(LEGEND_TITLE)) }
        LEGEND_WORDS.forEach { word -> composeRule.onAllNodes(hasText(word))[0].performScrollTo().assertIsDisplayed() }
        DeviceEvidence.record("v1-legend-paths")
    }

    private fun MapLibreMap.missing(signs: Map<String, GeoPoint>): Set<String> =
        composeRule.runOnUiThread {
            signs
                .filterNot { (layer, point) -> queryRenderedFeatures(pixel(point), layer).isNotEmpty() }
                .keys
        }

    private fun MapLibreMap.pixel(point: GeoPoint): PointF =
        projection.toScreenLocation(LatLng(latitude = point.latitude, longitude = point.longitude))

    private fun MapLibreMap.zoom(): String =
        composeRule.runOnUiThread {
            val view = requireNotNull(composeRule.attachedMapView())
            "powiększeniu ${cameraPosition.zoom}, mapa ${view.width}×${view.height} px"
        }

    private companion object {
        const val BUILDING = "A-1"
        const val ENTRANCES_LAYER = "wejscia"

        /** Długość przykładowego odcinka na wschód od wejścia: ok. 14 m, w widoku mapy przy powiększeniu wejścia. */
        const val SPAN_DEGREES = 0.0002
        const val LEGEND_BUTTON = "Legenda i źródła mapy"
        const val LEGEND_TITLE = "Legenda"
        const val CLOSE = "Zamknij"
        val LEGEND_WORDS =
            listOf("Ścieżka dostosowana", "Pochylnia", "Wejście dostępne", "Wejście niedostępne", "Wejście bez danych")
    }
}
