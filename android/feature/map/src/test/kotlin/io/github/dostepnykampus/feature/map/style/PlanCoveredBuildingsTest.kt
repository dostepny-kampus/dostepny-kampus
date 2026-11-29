/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.model.GeoArea
import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val C19_WEST = 9.0
private const val C20_WEST = 0.0

/**
 * Budynek, którego kontur przykrywa plan piętra innego budynku, na syntetycznej mapie: C-19 ma plan, C-20 leży pod
 * ścianą tego planu, A-3 poza nią. To nie dane PWr.
 *
 * Wymagania: US16.1
 */
class PlanCoveredBuildingsTest {
    private val catalog =
        BuildingCatalog(
            buildings = listOf(shiftedBuilding("C-19"), shiftedBuilding("C-20"), shiftedBuilding("A-3")),
            entrances = emptyList(),
            attribution = "",
            detailed = setOf("C-19"),
        )
    private val data = campusMapData(catalog)

    /** Symbol i kontur budynku pod ścianą widocznego piętra znikają razem z symbolem budynku planu. */
    @Test
    fun hidesCoveredBuilding() {
        val look = look(wall = wall(C19_WEST, C20_WEST))
        assertEquals(listOf(true, true, false), look.underPlan, "Kontur pod planem nie zniknął")
        assertFalse(look.shows("C-19"), "Symbol budynku planu leży na planie")
        assertFalse(look.shows("C-20"), "Symbol C-20 leży na planie C-19")
        assertTrue(look.shows("A-3"), "Symbol budynku poza planem zniknął")
    }

    /** Budynek poza ścianą piętra zostaje: ani jego symbol, ani kontur nie znikają. */
    @Test
    fun keepsBuildingBesideWall() {
        val look = look(wall = wall(C19_WEST))
        assertEquals(listOf(true, false, false), look.underPlan, "Kontur poza planem zniknął")
        assertTrue(look.shows("C-20"), "Symbol poza ścianą piętra zniknął")
    }

    /** Piętro bez ściany niczego nie przykrywa. */
    @Test
    fun keepsAllWithoutWall() {
        val look = look(wall = GeoMultiPolygon(emptyList()))
        assertEquals(listOf(true, false, false), look.underPlan, "Piętro bez ściany przykryło kontur")
        assertTrue(look.shows("C-20"), "Piętro bez ściany ukryło symbol")
    }

    private fun look(wall: GeoArea): SelectionLook {
        val floor = RoomList(source = "", floorOutline = wall, rooms = emptyList())
        val plan = ShownPlan(building = "C-19", floors = emptyList(), floor = "P0", rooms = mapOf("P0" to floor))
        return selectionLook(data, data.selection().copy(plan = plan))
    }

    private fun wall(vararg wests: Double): GeoArea =
        GeoMultiPolygon(
            wests.map { west ->
                val east = west + 0.6
                val ring =
                    listOf(
                        GeoPoint(longitude = west - 0.1, latitude = -0.1),
                        GeoPoint(longitude = east, latitude = -0.1),
                        GeoPoint(longitude = east, latitude = 0.6),
                        GeoPoint(longitude = west - 0.1, latitude = 0.6),
                    )
                GeoPolygon(listOf(ring + ring.first()))
            },
        )

    private fun SelectionLook.shows(symbol: String): Boolean = passes(filter = labelsFilter, properties = label(symbol))

    private fun label(text: String): JsonObject = buildJsonObject { put(LABEL, JsonPrimitive(text)) }
}
