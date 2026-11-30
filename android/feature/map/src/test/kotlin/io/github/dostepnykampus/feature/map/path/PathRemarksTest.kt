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
 * Miejsce znaku uwag: pochylnia do 1 m od linii odcinka zbiera jego uwagę, reszta uwag stoi w połowie odcinka.
 * Odcinki i pochylnie testowe (nie dane PWr); 0,000005° szerokości to ok. 0,56 m.
 *
 * Wymagania: US1.4
 */
class PathRemarksTest {
    /** Wiersz: pochylnia 0,56 m od linii → jedna pochylnia z uwagą w miejscu pochylni. */
    @Test
    fun putsRemarkOnNearRamp() {
        val network = PathNetwork(paths = listOf(path("1", "Brak przestrzeni manewrowej")), ramps = listOf(NEAR))

        val texts = listOf("Brak przestrzeni manewrowej")
        val expected = PathRemark(id = "1", texts = texts, location = NEAR.location, atRamp = true)
        assertEquals(listOf(expected), network.remarks(), "uwaga przy pochylni")
    }

    /** Wiersz: pochylnia 5,6 m od linii → znak uwagi w połowie odcinka, pochylnia bez uwagi. */
    @Test
    fun keepsRemarkHalfwayWithoutNearRamp() {
        val path = path("1", "Na ścieżkę wystaje krzak")
        val network = PathNetwork(paths = listOf(path), ramps = listOf(FAR))

        val texts = listOf("Na ścieżkę wystaje krzak")
        val expected = PathRemark(id = "1", texts = texts, location = halfwayAlong(path.line))
        assertEquals(listOf(expected), network.remarks(), "uwaga w połowie odcinka")
    }

    /** Wiersz: dwa odcinki z uwagą przy tej samej pochylni → jedna pochylnia z obiema uwagami, po kolei. */
    @Test
    fun gathersRemarksOfRamp() {
        val network = PathNetwork(paths = listOf(path("1", "Pierwsza"), path("2", "Druga")), ramps = listOf(NEAR))

        val texts = listOf("Pierwsza", "Druga")
        val expected = PathRemark(id = "1", texts = texts, location = NEAR.location, atRamp = true)
        assertEquals(listOf(expected), network.remarks(), "jedna pochylnia, dwie uwagi")
    }

    /** Wiersz: dwie pochylnie do 1 m → uwaga przy bliższej linii. */
    @Test
    fun picksNearestRamp() {
        val closer = Ramp(id = "bliższa", location = GeoPoint(longitude = 17.0007, latitude = 51.000001))
        val network = PathNetwork(paths = listOf(path("1", "Uwaga")), ramps = listOf(NEAR, closer))

        assertEquals(closer.location, network.remarks().single().location, "bliższa pochylnia")
    }

    /** Wiersz: uwaga z samych spacji → brak znaku. */
    @Test
    fun skipsBlankRemark() {
        val network = PathNetwork(paths = listOf(path("1", "  ")), ramps = listOf(NEAR))

        assertEquals(emptyList<PathRemark>(), network.remarks(), "bez znaku")
    }

    private fun path(id: String, remarks: String) = AccessiblePath(id = id, line = LINE, remarks = remarks)

    private companion object {
        val LINE = listOf(GeoPoint(longitude = 17.0, latitude = 51.0), GeoPoint(longitude = 17.001, latitude = 51.0))
        val NEAR = Ramp(id = "blisko", location = GeoPoint(longitude = 17.0005, latitude = 51.000005))
        val FAR = Ramp(id = "daleko", location = GeoPoint(longitude = 17.0005, latitude = 51.00005))
    }
}
