/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.location

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Punkt startowy mapy wyboru miejsca: budynek główny, pierwszy budynek albo środek kampusu. Wymagania: US4.1 */
class PlacePickerStartTest {
    private val side = Building(symbol = "B-1", name = null, outline = square(longitude = 17.07, latitude = 51.12))
    private val main = Building(symbol = "A-1", name = null, outline = square(longitude = 17.06, latitude = 51.11))

    @Test
    fun startsAtMainBuildingCenter() {
        val start = startPoint(listOf(side, main))
        assertEquals(17.0605, start.longitude, DELTA, "środek A-1 w długości")
        assertEquals(51.1105, start.latitude, DELTA, "środek A-1 w szerokości")
    }

    @Test
    fun startsAtFirstBuilding() {
        val start = startPoint(listOf(side))
        assertEquals(17.0705, start.longitude, DELTA, "środek pierwszego budynku")
    }

    @Test
    fun startsAtCampusCenter() {
        assertEquals(17.0603, startPoint(emptyList()).longitude, DELTA, "środek kampusu")
    }

    private fun square(longitude: Double, latitude: Double): GeoPolygon =
        GeoPolygon(
            rings =
                listOf(
                    listOf(
                        GeoPoint(longitude = longitude, latitude = latitude),
                        GeoPoint(longitude = longitude + SIDE, latitude = latitude),
                        GeoPoint(longitude = longitude + SIDE, latitude = latitude + SIDE),
                        GeoPoint(longitude = longitude, latitude = latitude + SIDE),
                        GeoPoint(longitude = longitude, latitude = latitude),
                    ),
                ),
        )

    private companion object {
        const val DELTA = 1e-9
        const val SIDE = 0.001
    }
}
