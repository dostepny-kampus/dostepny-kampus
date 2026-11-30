/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.geo.path

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Odcinek ścieżki dostosowanej, do którego należy punkt bariery: najbliższy w promieniu 5 m. */
class NearestPathTest {
    /**
     * Punkt 3 m od odcinka należy do niego.
     *
     * Wymagania: US1.3, US1.4
     */
    @Test
    fun linksPointThreeMetersAway() {
        val nearest = nearestPath(north(meters = 3.0), listOf(path(id = "p-1", northMeters = 0.0)))
        assertEquals("p-1", nearest?.id, "punkt 3 m od odcinka należy do niego")
    }

    /** Punkt 6 m od odcinka nie należy do żadnego. Wymagania: US1.3, US1.4 */
    @Test
    fun leavesPointSixMetersAway() {
        val nearest = nearestPath(north(meters = 6.0), listOf(path(id = "p-1", northMeters = 0.0)))
        assertNull(nearest, "punkt 6 m od odcinka nie należy do niego")
    }

    /** Z dwóch odcinków w promieniu wygrywa bliższy, choć stoi dalej na liście. Wymagania: US1.3, US1.4 */
    @Test
    fun picksNearerOfTwoPaths() {
        val paths = listOf(path(id = "dalszy", northMeters = 0.0), path(id = "blizszy", northMeters = 4.0))
        assertEquals("blizszy", nearestPath(north(meters = 3.0), paths)?.id, "wygrywa bliższy odcinek")
    }

    private fun north(meters: Double): GeoPoint = GeoPoint(longitude = LON, latitude = LAT + meters / METERS_PER_DEGREE)

    private fun path(id: String, northMeters: Double): AccessiblePath {
        val latitude = LAT + northMeters / METERS_PER_DEGREE
        val line =
            listOf(
                GeoPoint(longitude = LON - SPAN, latitude = latitude),
                GeoPoint(longitude = LON + SPAN, latitude = latitude),
            )
        return AccessiblePath(id = id, line = line)
    }

    private companion object {
        const val LON = 17.06209
        const val LAT = 51.10785
        const val SPAN = 0.0005
        const val METERS_PER_DEGREE = 111_195.0
    }
}
