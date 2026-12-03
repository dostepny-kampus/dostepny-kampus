/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.submission.content

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.core.model.submission.SubmissionKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * Treść zgłoszenia szybkiego z grupy barier, zdjęć i miejsca, wspólna dla zgłoszenia szybkiego i dialogu głosowego.
 *
 * Wymagania: BR-14, US4.6, BR-8
 */
class QuickContentTest {
    private val point = GeoPoint(longitude = 17.06, latitude = 51.11)

    /** Wiersz: w konturze odpowiedź o piętro trafia do zgłoszenia razem z grupą, zdjęciem i dokładnością. */
    @Test
    fun keepsAnsweredFloorInBuilding() {
        val place = QuickPlace(point = point, accuracyMeters = 6.0, isInBuilding = true)

        val content =
            quickContent(
                group = BarrierGroup.VERTICAL_CIRCULATION,
                photoIds = listOf("zdjecie-1"),
                place = place,
                floor = answeredFloor(floorId = null, number = 2),
            )

        assertEquals(SubmissionKind.QUICK, content.kind, "rodzaj zgłoszenia")
        assertEquals(point, content.location, "miejsce zgłoszenia")
        assertEquals(listOf("zdjecie-1"), content.photoIds, "zdjęcia zgłoszenia")
        assertEquals(6.0, content.accuracyMeters, "dokładność pozycji")
        assertEquals(SubmissionFloor(number = 2), content.floor, "piętro z odpowiedzi w konturze")
        assertEquals(BarrierGroup.VERTICAL_CIRCULATION, content.barrierGroup, "grupa barier")
        assertNull(content.buildingSymbol, "budynek ustala serwer")
    }

    /** Wiersz: poza konturem zgłoszenie idzie bez piętra, choć osoba je wybrała. */
    @Test
    fun dropsFloorOutside() {
        val place = QuickPlace(point = point, accuracyMeters = 6.0, isInBuilding = false)

        val content =
            quickContent(
                group = BarrierGroup.TOILETS,
                photoIds = listOf("zdjecie-1"),
                place = place,
                floor = SubmissionFloor(number = 1),
            )

        assertNull(content.floor, "poza konturem bez piętra")
    }

    /** Wiersz: piętro i wejście z miejsca mają pierwszeństwo przed odpowiedzią i wejściem z trasy. */
    @Test
    fun prefersPlaceFloorAndEntrance() {
        val place =
            QuickPlace(
                point = point,
                accuracyMeters = null,
                isInBuilding = true,
                floorId = "a1-0",
                entranceId = "A-1-w1",
            )

        val content =
            quickContent(
                group = BarrierGroup.ENTRANCE_AND_DOORS,
                photoIds = listOf("zdjecie-1"),
                place = place,
                floor = SubmissionFloor(number = 3),
                entranceId = "A-1-w2",
            )

        assertEquals(SubmissionFloor(floorId = "a1-0"), content.floor, "piętro miejsca")
        assertEquals("A-1-w1", content.entranceId, "wejście miejsca")
    }

    /** Wiersz: piętro z danych PWr ma pierwszeństwo przed numerem, a bez obu nie ma piętra. */
    @Test
    fun choosesAnsweredFloor() {
        assertEquals(
            SubmissionFloor(floorId = "a1-2"),
            answeredFloor(floorId = "a1-2", number = 2),
            "piętro z danych PWr przed numerem",
        )
        assertEquals(SubmissionFloor(number = 2), answeredFloor(floorId = null, number = 2), "numer piętra")
        assertNull(answeredFloor(floorId = null, number = null), "„Nie wiem” bez piętra")
    }
}
