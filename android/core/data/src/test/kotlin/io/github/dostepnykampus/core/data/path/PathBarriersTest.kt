/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.path

import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.submission.Severity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Bariery poza budynkiem związane z odcinkiem ścieżki dostosowanej. */
class PathBarriersTest {
    /**
     * Bariera poza budynkiem 3 m od odcinka należy do niego, a bariera w budynku w tym samym miejscu nie.
     *
     * Wymagania: US1.3, US1.4, NFR-19
     */
    @Test
    fun linksOnlyOutdoorBarriers() {
        val outside = barrier(id = "poza", symbol = null)
        val inside = barrier(id = "w-budynku", symbol = "A-1")

        val linked = NETWORK.barrierPaths(listOf(outside, inside))
        assertEquals(mapOf("poza" to "p-1"), linked, "tylko bariera poza budynkiem należy do odcinka")
    }

    /**
     * Odcinek z „Blokadą” poza budynkiem jest zablokowany, a odcinek z barierą o mniejszej uciążliwości nie.
     *
     * Wymagania: US1.3, US1.4, NFR-19
     */
    @Test
    fun blocksOnlyPathsWithBlockingBarrier() {
        val blocking = barrier(id = "blokada", symbol = null)
        val lighter = barrier(id = "utrudnienie", symbol = null, severity = Severity.ONLY_WITH_HELP)

        assertEquals(setOf("p-1"), NETWORK.blockedPaths(listOf(blocking, lighter)), "odcinek z blokadą")
        assertEquals(emptySet<String>(), NETWORK.blockedPaths(listOf(lighter)), "bez blokady odcinek przejezdny")
    }

    private fun barrier(id: String, symbol: String?, severity: Severity = Severity.BLOCKING): AcceptedBarrier =
        AcceptedBarrier(
            id = id,
            location = GeoPoint(longitude = LON, latitude = LAT + NORTH_METERS / METERS_PER_DEGREE),
            severity = severity,
            type = null,
            buildingSymbol = symbol,
            verifiedAt = null,
        )

    private companion object {
        const val LON = 17.06209
        const val LAT = 51.10785
        const val NORTH_METERS = 3.0
        const val METERS_PER_DEGREE = 111_195.0
        val LINE =
            listOf(
                GeoPoint(longitude = LON - 0.0005, latitude = LAT),
                GeoPoint(longitude = LON + 0.0005, latitude = LAT),
            )
        val NETWORK = PathNetwork(paths = listOf(AccessiblePath(id = "p-1", line = LINE)), ramps = emptyList())
    }
}
