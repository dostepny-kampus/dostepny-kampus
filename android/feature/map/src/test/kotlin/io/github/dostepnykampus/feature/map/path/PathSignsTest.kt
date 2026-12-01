/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import io.github.dostepnykampus.core.geo.halfwayAlong
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Uwaga odcinka z pochylnią do 1 m od linii należy do tej pochylni; pozostałe uwagi mają znak w połowie odcinka.
 *
 * Wymagania: US1.4
 */
class PathSignsTest {
    /**
     * Wiersz: uwaga odcinka z pochylnią 0,1 m od linii jest w pochylni i nie ma znaku „Uwaga na ścieżce”.
     * Scenariusz (częściowo): przegladanie-mapy.feature: Dotknięcie pochylni pokazuje uwagę odcinka, na którym leży
     */
    @Test
    fun givesRemarkToRampOnPath() {
        val signs = PathNetwork(paths = listOf(NEAR_A), ramps = listOf(ON_PATH)).signs()

        assertEquals(emptyList<PathRemark>(), signs.remarks, "bez znaku uwagi na odcinku z pochylnią")
        assertEquals(listOf(rampNote(ON_PATH, BRAK)), signs.ramps, "uwaga w pochylni")
    }

    /** Pochylnia 2,2 m od linii nie bierze uwagi: odcinek ma znak w połowie, a pochylnia jest bez uwag. */
    @Test
    fun keepsRemarkOfPathWithFarRamp() {
        val signs = PathNetwork(paths = listOf(NEAR_A), ramps = listOf(FAR)).signs()

        val halfway = PathRemark(id = NEAR_A.id, text = BRAK, location = halfwayAlong(LINE))
        assertEquals(listOf(halfway), signs.remarks, "znak uwagi w połowie odcinka")
        assertEquals(listOf(rampNote(FAR)), signs.ramps, "pochylnia bez uwag")
    }

    /** Dwa odcinki przy jednej pochylni: obie uwagi w pochylni, w kolejności odcinków; najbliższa pochylnia wygrywa. */
    @Test
    fun gathersRemarksOfNearestRamp() {
        val other = AccessiblePath(id = "s-2", line = LINE, remarks = KRZAK)
        val blank = AccessiblePath(id = "s-3", line = LINE, remarks = "  ")
        val network = PathNetwork(paths = listOf(NEAR_A, other, blank), ramps = listOf(CLOSE, ON_PATH))

        val signs = network.signs()

        assertEquals(listOf(rampNote(CLOSE), rampNote(ON_PATH, BRAK, KRZAK)), signs.ramps, "uwagi u najbliższej")
        assertEquals(emptyList<PathRemark>(), signs.remarks, "bez znaków uwag")
    }

    private fun rampNote(ramp: Ramp, vararg remarks: String) =
        RampNote(id = ramp.id, location = ramp.location, remarks = remarks.toList())

    private companion object {
        const val BRAK = "Brak przestrzeni manewrowej"
        const val KRZAK = "Na ścieżkę wystaje krzak"
        val LINE = listOf(GeoPoint(longitude = 0.1, latitude = 0.1), GeoPoint(longitude = 0.1, latitude = 0.2))
        val NEAR_A = AccessiblePath(id = "s-1", line = LINE, remarks = BRAK)

        /** 0,000 001° długości to około 0,11 m na tej szerokości. */
        val ON_PATH = Ramp(id = "p-1", location = GeoPoint(longitude = 0.100_001, latitude = 0.15))
        val CLOSE = Ramp(id = "p-0", location = GeoPoint(longitude = 0.100_005, latitude = 0.15))
        val FAR = Ramp(id = "p-2", location = GeoPoint(longitude = 0.100_02, latitude = 0.15))
    }
}
