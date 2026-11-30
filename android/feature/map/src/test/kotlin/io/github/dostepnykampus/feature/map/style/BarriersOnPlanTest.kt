/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.withBarriers
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Bariery na planie piętra: tylko piętro planu, bez piętra na każdym, inne budynki bez zmian. Bariera z numerem
 * piętra zamiast identyfikatora (budynek podstawowy) stoi na piętrze planu o tym numerze.
 *
 * Wymagania: US16.1, BR-14
 */
class BarriersOnPlanTest {
    @Test
    fun keepsBarriersOfChosenFloor() {
        assertEquals(
            listOf("z-p1", "z-bez", "z-antresola", "z-inny"),
            shown(building = "A-1", floor = "P1", order = 1),
            "Plan 1 piętra A-1 nie pokazał bariery swojego piętra, bariery bez piętra albo bariery innego budynku",
        )
    }

    @Test
    fun hidesBarrierOfOtherFloor() {
        assertEquals(
            listOf("z-p0", "z-bez", "z-antresola", "z-inny"),
            shown(building = "A-1", floor = "P0", order = 0),
            "Plan parteru A-1 pokazał barierę 1 albo 2 piętra",
        )
    }

    @Test
    fun matchesFloorNumberToPlan() {
        assertEquals(
            listOf("z-nr2", "z-bez", "z-antresola", "z-inny"),
            shown(building = "A-1", floor = "P2", order = 2),
            "Plan 2 piętra A-1 nie pokazał bariery z numerem piętra 2",
        )
    }

    @Test
    fun showsAllWithoutPlan() {
        assertEquals(
            listOf("z-p1", "z-p0", "z-nr2", "z-bez", "z-antresola", "z-inny"),
            shown(building = null, floor = null, order = null),
            "Bez planu mapa nie pokazała wszystkich barier",
        )
    }

    private fun shown(building: String?, floor: String?, order: Int?): List<String> {
        val filter = barriersOnPlan(building = building, floor = floor, order = order)
        val barriers = campusMapData(styleCatalog()).withBarriers(BARRIERS).barriers
        val features = barriers.jsonObject.getValue("features").jsonArray
        return features
            .asSequence()
            .map { it.jsonObject.getValue("properties").jsonObject }
            .filter { passes(filter = filter, properties = it) }
            .map { it.getValue("id").jsonPrimitive.content }
            .toList()
    }

    private companion object {
        val BARRIERS =
            listOf(
                barrier(id = "z-p1", symbol = "A-1", floor = SubmissionFloor(floorId = "P1")),
                barrier(id = "z-p0", symbol = "A-1", floor = SubmissionFloor(floorId = "P0")),
                barrier(id = "z-nr2", symbol = "A-1", floor = SubmissionFloor(number = 2)),
                barrier(id = "z-bez", symbol = "A-1", floor = null),
                barrier(id = "z-antresola", symbol = "A-1", floor = SubmissionFloor(number = 1, isMezzanine = true)),
                barrier(id = "z-inny", symbol = "C-13", floor = SubmissionFloor(floorId = "P1")),
            )

        fun barrier(id: String, symbol: String, floor: SubmissionFloor?) =
            AcceptedBarrier(
                id = id,
                location = GeoPoint(longitude = 17.0, latitude = 51.0),
                severity = Severity.BLOCKING,
                type = null,
                buildingSymbol = symbol,
                verifiedAt = null,
                floor = floor,
            )
    }
}
