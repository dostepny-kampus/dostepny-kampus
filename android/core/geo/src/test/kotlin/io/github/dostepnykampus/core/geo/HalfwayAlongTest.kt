/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.geo

import io.github.dostepnykampus.core.model.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.math.PI
import kotlin.math.cos

/** Punkt w połowie długości odcinka ścieżki, na którym stoi znak „Uwaga na ścieżce”. Wymagania: US1.4 */
class HalfwayAlongTest {
    /** Odcinek z dwóch punktów: połowa leży w środku między nimi. */
    @Test
    fun findsMiddleOfStraightLine() {
        val end = START.northBy(meters = 40.0)
        val halfway = halfwayAlong(listOf(START, end))
        assertEquals(20.0, START.metersTo(halfway), TOLERANCE_METERS, "połowa prostego odcinka")
    }

    /**
     * Odcinek w kształcie litery L, 100 m na północ i 20 m na wschód: połowa długości leży 60 m na północ, na
     * pierwszym ramieniu, a nie w środku obwiedni ani w punkcie załamania.
     */
    @Test
    fun followsLineNotBoundingBox() {
        val corner = START.northBy(meters = 100.0)
        val end = corner.eastBy(meters = 20.0)
        val halfway = halfwayAlong(listOf(START, corner, end))
        assertEquals(START.longitude, halfway.longitude, 1e-9, "połowa leży na pierwszym ramieniu")
        assertEquals(60.0, START.metersTo(halfway), TOLERANCE_METERS, "60 m wzdłuż linii od początku")
    }

    private companion object {
        val START = GeoPoint(longitude = 17.06, latitude = 51.11)
        const val TOLERANCE_METERS = 0.05

        /** Metry na stopień szerokości przy promieniu Ziemi, którego używa Turf. */
        const val METERS_PER_DEGREE = 6_371_008.8 * PI / 180

        fun GeoPoint.northBy(meters: Double): GeoPoint = copy(latitude = latitude + meters / METERS_PER_DEGREE)

        fun GeoPoint.eastBy(meters: Double): GeoPoint {
            val perDegree = METERS_PER_DEGREE * cos(latitude * PI / 180)
            return copy(longitude = longitude + meters / perDegree)
        }
    }
}
