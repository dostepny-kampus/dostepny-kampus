/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import io.github.dostepnykampus.feature.map.campus.withBarriers
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Warstwy wejść i zgłoszeń przy planie piętra budynku „Budynek testowy” (nie dane PWr): wejścia budynku i
 * zgłoszenia jego piętra są widoczne, zgłoszenia innych pięter nie.
 *
 * Wymagania: US16.1
 */
class PlanLayersTest {
    private val entrance =
        Entrance(
            id = "node/1",
            buildingSymbol = "C-13",
            name = null,
            isMain = true,
            type = "yes",
            location = GeoPoint(longitude = 0.2, latitude = 0.2),
            marking = EntranceMarking.ACCESSIBLE,
        )
    private val data =
        campusMapData(BuildingCatalog(styleCatalog().buildings, listOf(entrance), attribution = ""))
            .withBarriers(listOf(barrier(id = "z-p1", floor = "P1"), barrier(id = "z-p0", floor = "P0")))
    private val look =
        selectionLook(data, data.selection(building = "C-13").copy(plan = plan(floor = "P1")))

    /**
     * Wejście budynku planu zostaje na mapie.
     * Scenariusz: przegladanie-mapy.feature: Plan piętra pokazuje wejścia i zgłoszenia przyjęte tego piętra
     */
    @Test
    fun showsEntrancesOfPlanBuilding() {
        assertTrue(
            passes(filter = look.entrancesFilter, properties = features(data.entrances).single()),
            "Przy planie piętra zniknęło wejście budynku planu",
        )
    }

    /**
     * Zgłoszenie piętra planu zostaje na mapie.
     * Scenariusz: przegladanie-mapy.feature: Plan piętra pokazuje wejścia i zgłoszenia przyjęte tego piętra
     */
    @Test
    fun showsReportsOfPlanFloor() {
        assertTrue("z-p1" in shown(), "Przy planie P1 mapa nie pokazała zgłoszenia tego piętra")
    }

    /**
     * Zgłoszenie innego piętra znika z mapy.
     * Scenariusz: przegladanie-mapy.feature: Plan piętra pokazuje wejścia i zgłoszenia przyjęte tego piętra
     */
    @Test
    fun hidesReportsOfOtherFloors() {
        assertEquals(listOf("z-p1"), shown(), "Przy planie P1 mapa pokazała zgłoszenie innego piętra")
    }

    private fun shown(): List<String> =
        features(data.barriers)
            .filter { passes(filter = look.barriersFilter, properties = it) }
            .map { it.getValue("id").jsonPrimitive.content }

    private fun features(collection: JsonElement): List<JsonObject> =
        collection
            .jsonObject
            .getValue("features")
            .jsonArray
            .map { it.jsonObject.getValue("properties").jsonObject }

    private fun plan(floor: String): ShownPlan {
        val rooms = RoomList(source = "", floorOutline = GeoMultiPolygon(emptyList()), rooms = emptyList())
        return ShownPlan(building = "C-13", floors = emptyList(), floor = floor, rooms = mapOf(floor to rooms))
    }

    private fun barrier(id: String, floor: String) =
        AcceptedBarrier(
            id = id,
            location = GeoPoint(longitude = 0.3, latitude = 0.3),
            severity = Severity.BLOCKING,
            type = null,
            buildingSymbol = "C-13",
            verifiedAt = null,
            floor = SubmissionFloor(floorId = floor),
        )
}
