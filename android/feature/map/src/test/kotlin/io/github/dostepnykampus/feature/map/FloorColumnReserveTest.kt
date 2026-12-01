/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.START_ZOOM
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.plan.FloorColumn
import io.github.dostepnykampus.feature.map.scene.MapWithColumn
import io.github.dostepnykampus.feature.map.scene.besideFloorColumn
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.pow

/**
 * Rezerwa kamery na kolumnę pięter po „Pokaż budynek na mapie”: zmierzona szerokość kolumny, także zanim plan
 * pojawi się na mapie.
 *
 * Wymagania: US16.1, NFR-20, NFR-53
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h800dp")
class FloorColumnReserveTest {
    @get:Rule
    val compose = createComposeRule()

    private val view = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.11), zoom = START_ZOOM)

    /** Czcionka 100 %: lewy brzeg szerokiego budynku stoi tuż za zmierzoną kolumną. */
    @Test
    fun reservesMeasuredColumnWidth() {
        checkReserve()
    }

    /** Czcionka 200 %: lewy brzeg szerokiego budynku stoi tuż za zmierzoną, szerszą kolumną. */
    @Test
    @Config(fontScale = 2f)
    fun reservesColumnWidthAt200() {
        checkReserve()
    }

    /** Bez planu kolumny nie widać, a kamera dostaje tę samą szerokość co przy widocznej kolumnie. */
    @Test
    @Config(fontScale = 2f)
    fun measuresColumnBeforePlanShows() {
        val plan = mutableStateOf<ShownPlan?>(null)
        val hidden = measure(plan).first
        plan.value = PLAN
        compose.waitForIdle()
        assertEquals("szerokość kolumny bez planu", measured(), hidden)
    }

    private fun checkReserve() {
        val (width, density) = measure(mutableStateOf(PLAN))
        val columnDp = with(density) { measured().toDp().value.toDouble() }
        val size = with(density) { IntSize(width = MAP_DP.dp.roundToPx(), height = MAP_DP.dp.roundToPx()) }
        val map = MapWithColumn(catalog = CATALOG, layers = layers(), size = size, column = width)

        val camera = density.besideFloorColumn(camera = view, symbol = SYMBOL, map = map)

        assertEquals("szerokość z pomiaru", columnDp, with(density) { width.toDp().value.toDouble() }, DP)
        assertEquals("budynek za kolumną", columnDp, screenDp(longitude = WIDE.west, camera = camera), DP)
    }

    private fun measured(): Int {
        val column = compose.onNodeWithTag(COLUMN).fetchSemanticsNode()
        return column.size.width
    }

    private fun measure(plan: State<ShownPlan?>): Pair<Int, Density> {
        var width = 0
        lateinit var density: Density
        compose.setContent {
            density = LocalDensity.current
            DostepnyKampusTheme {
                Column {
                    FloorColumn(
                        plan = plan.value,
                        onChoose = { _, _ -> },
                        onWidth = { width = it },
                        modifier = Modifier.testTag(COLUMN),
                    )
                }
            }
        }
        compose.waitForIdle()
        return width to density
    }

    private fun layers(): CampusMapData =
        CampusMapData(
            buildings = JsonObject(emptyMap()),
            labels = emptyList(),
            labelPoints = JsonObject(emptyMap()),
            entrances = JsonObject(emptyMap()),
            start = null,
            outlinesBySymbol = mapOf(SYMBOL to WIDE),
        )

    private fun screenDp(longitude: Double, camera: MapCamera): Double =
        MAP_DP / 2 + (longitude - camera.center.longitude) * dpPerDegree()

    private companion object {
        const val COLUMN = "kolumna"
        const val SYMBOL = "C-13"
        const val MAP_DP = 411.0
        const val DP = 0.5
        val HALF = 300.0 / dpPerDegree()
        val CATALOG =
            BuildingCatalog(
                buildings = emptyList(),
                entrances = emptyList(),
                attribution = "",
                detailed = setOf(SYMBOL),
            )
        val PLAN =
            ShownPlan(
                building = SYMBOL,
                floors = (-1..3).map { Floor(id = "P$it", label = "$it piętro", order = it) },
                floor = "P0",
                rooms = emptyMap(),
            )
        val WIDE = CampusBounds(west = 17.06 - HALF, south = 51.1099, east = 17.06 + HALF, north = 51.1101)

        fun dpPerDegree(): Double = 512.0 * 2.0.pow(START_ZOOM) / 360.0
    }
}
