/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.model.room.RoomCategory
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Wzór planu: kreski klatki schodowej i kropki toalety dostosowanej, filtrowane piętrem. Wymagania: US16.1, NFR-21 */
class MapStylePatternTest {
    @Test
    fun filtersPatternByFloor() {
        val stairs = patternLayers(floor = "P1").getValue(planPatternLayer(RoomCategory.STAIRCASE))
        assertEquals(
            planPatternFilter(floor = "P1", category = RoomCategory.STAIRCASE),
            stairs.getValue("filter"),
            "Wzór klatki schodowej nie filtruje wybranego piętra",
        )
    }

    @Test
    fun floorChangesOnlyFilter() {
        val onP0 = patternLayers(floor = "P0")
        val onP1 = patternLayers(floor = "P1")
        assertEquals(onP0.keys, onP1.keys, "Zmiana piętra zmienia warstwy wzoru")
        onP0.forEach { (id, layer) ->
            val other = onP1.getValue(id)
            assertEquals(layer.minus("filter"), other.minus("filter"), "Zmiana piętra zmienia coś poza filtrem")
        }
    }

    @Test
    fun patternOnStairsAndToilet() {
        val ids = planPatternLayers(floor = "P1").map { it.getValue("id").jsonPrimitive.content }
        val expected = listOf(RoomCategory.STAIRCASE, RoomCategory.ACCESSIBLE_TOILET).map(::planPatternLayer)
        assertEquals(expected, ids, "Wzór nie jest tylko na klatce schodowej i toalecie dostosowanej")
    }

    private fun patternLayers(floor: String): Map<String, JsonObject> =
        planPatternLayers(floor).associateBy { it.getValue("id").jsonPrimitive.content }
}
