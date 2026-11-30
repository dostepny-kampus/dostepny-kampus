/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.plan

import io.github.dostepnykampus.core.data.building.ServerEntrances
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.style.planFeatures
import io.github.dostepnykampus.feature.map.style.planSignImage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Plan piętra po „Pokaż na planie” w budynku szczegółowym na danych testowych: wybrane piętro, etykiety
 * kolumny pięter, znaki planu tego piętra i źródło planu.
 *
 * Wymagania: US16.1
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FloorPlanDataTest {
    /**
     * Wiersz: A-1, plan 1 piętra z windą i schodami, trzy etykiety pięter.
     * Scenariusz (przykład: A-1): przegladanie-mapy.feature:
     *   Plan piętra w budynku szczegółowym
     */
    @Test
    fun showsFloorPlanOfA1() =
        runTest(UnconfinedTestDispatcher()) {
            assertShownPlan(
                symbol = "A-1",
                floor = "P1",
                labels = listOf("1 piętro", "Parter", "Piwnica"),
                signs = listOf(RoomCategory.ELEVATOR, RoomCategory.STAIRCASE),
            )
        }

    /**
     * Wiersz: B-1, plan parteru z toaletą dostosowaną, dwie etykiety pięter.
     * Scenariusz (przykład: B-1): przegladanie-mapy.feature:
     *   Plan piętra w budynku szczegółowym
     */
    @Test
    fun showsFloorPlanOfB1() =
        runTest(UnconfinedTestDispatcher()) {
            assertShownPlan(
                symbol = "B-1",
                floor = "P0",
                labels = listOf("Parter", "Piwnica"),
                signs = listOf(RoomCategory.ACCESSIBLE_TOILET),
            )
        }

    private fun TestScope.assertShownPlan(
        symbol: String,
        floor: String,
        labels: List<String>,
        signs: List<RoomCategory>,
    ) {
        val plan = MapPlan(TestPlans(), ServerEntrances { emptyList() })
        val shown = MutableStateFlow<ShownPlan?>(null)
        backgroundScope.launch { plan.shown(MutableStateFlow(CATALOG)).collect { shown.value = it } }
        plan.show(MapFocus.Building(symbol = symbol, command = 1L, floor = floor))
        plan.camera(MapCamera(center = CENTERS.getValue(symbol), zoom = 18.0))
        val current = checkNotNull(shown.value) { "Po „Pokaż na planie” mapa nie pokazała planu budynku $symbol" }

        assertEquals(listOf(symbol, floor), listOf(current.building, current.floor), "Plan innego piętra niż wybrane")
        assertEquals(labels, floorOptions(current).items.map { it.label }, "Kolumna pięter bez etykiet z danych")
        assertEquals(signs.map(::planSignImage), signsOf(current), "Plan piętra bez znaków jego obiektów")
        val sources = current.rooms.values.map { it.source }
        assertEquals(List(sources.size) { SOURCE }, sources, "Plan bez źródła Politechnika Wrocławska")
    }

    private fun signsOf(plan: ShownPlan): List<String> {
        val collection = planFeatures(plan.rooms).jsonObject
        val features = collection.getValue("features").jsonArray
        val properties = features.map { feature -> feature.jsonObject.getValue("properties").jsonObject }
        val signs = properties.filter { it.text("kind") == "sign" && it.text("floor") == plan.floor }
        return signs.map { it.text("image") }
    }

    private fun Map<String, JsonElement>.text(key: String): String = getValue(key).jsonPrimitive.content

    private class TestPlans : FloorPlans {
        override suspend fun download(symbol: String): Boolean = true

        override suspend fun floors(symbol: String): FloorList =
            FloorList(source = SOURCE, floors = FLOORS.getValue(symbol))

        override suspend fun rooms(symbol: String, floor: String): RoomList =
            RoomList(source = SOURCE, floorOutline = AREA, rooms = ROOMS.getValue(symbol to floor).mapIndexed(::room))
    }

    private companion object {
        const val SOURCE = "Politechnika Wrocławska"
        val CENTERS =
            mapOf(
                "A-1" to GeoPoint(longitude = 17.00025, latitude = 51.00015),
                "B-1" to GeoPoint(longitude = 17.00085, latitude = 51.00015),
            )
        val CATALOG =
            BuildingCatalog(
                buildings = listOf(square(symbol = "A-1", west = 17.0), square(symbol = "B-1", west = 17.0006)),
                entrances = emptyList(),
                attribution = SOURCE,
                detailed = setOf("A-1", "B-1"),
            )
        val FLOORS =
            mapOf(
                "A-1" to
                    listOf(
                        Floor(id = "P-1", label = "Piwnica", order = -1),
                        Floor(id = "P0", label = "Parter", order = 0),
                        Floor(id = "P1", label = "1 piętro", order = 1),
                    ),
                "B-1" to
                    listOf(
                        Floor(id = "P-1", label = "Piwnica", order = -1),
                        Floor(id = "P0", label = "Parter", order = 0),
                    ),
            )
        val ROOMS =
            mapOf(
                ("A-1" to "P-1") to listOf(RoomCategory.CORRIDOR),
                ("A-1" to "P0") to listOf(RoomCategory.ACCESSIBLE_TOILET),
                ("A-1" to "P1") to listOf(RoomCategory.ELEVATOR, RoomCategory.STAIRCASE, RoomCategory.CLASSROOM),
                ("B-1" to "P-1") to listOf(RoomCategory.ELEVATOR),
                ("B-1" to "P0") to listOf(RoomCategory.ACCESSIBLE_TOILET, RoomCategory.CORRIDOR),
            )
        val CORNER_A = GeoPoint(longitude = 0.0, latitude = 0.0)
        val CORNER_B = GeoPoint(longitude = 1.0, latitude = 0.0)
        val CORNER_C = GeoPoint(longitude = 1.0, latitude = 1.0)
        val AREA = GeoPolygon(listOf(listOf(CORNER_A, CORNER_B, CORNER_C, CORNER_A)))

        fun room(index: Int, category: RoomCategory) =
            Room(
                id = "$index",
                number = null,
                function = category.name,
                category = category,
                geometry = AREA,
                labelPoint = GeoPoint(longitude = 0.5, latitude = 0.5),
                isLabelled = false,
            )
    }
}
