/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import io.github.dostepnykampus.core.geo.building.BuildingHint
import io.github.dostepnykampus.core.location.PositionAverage
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.feature.capture.navigation.ReportFormRoute
import io.github.dostepnykampus.feature.capture.report.A1
import io.github.dostepnykampus.feature.capture.report.form.ReportFloor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** „Dalej” z C1 do C2: miejsce z pomiaru i budynek po decyzji Zbierającego. Wymagania: US6, US6.2, BR-G4 */
class MeasuredPlaceTest {
    private val point = GeoPoint(longitude = 17.06209, latitude = 51.10785)
    private val average = PositionAverage(point, accuracyMeters = 0.8, fixCount = 30)
    private val a1 = Building(symbol = "A-1", name = "Gmach Główny", outline = GeoPolygon(listOf(List(4) { point })))

    private fun route(symbol: String?, name: String?) =
        ReportFormRoute(
            longitude = 17.06209,
            latitude = 51.10785,
            accuracyMeters = 0.8,
            buildingSymbol = symbol,
            buildingName = name,
        )

    private fun finished(place: PlaceChoice) = MeasureUiState.Finished(average, emptyMap(), place = place)

    /**
     * Wiersz: C1, „Dalej” → C2: budynek potwierdzony z nazwą idzie do formularza.
     * Scenariusz (przykład: wybierze budynek A-1): budynki-bez-szczegolow.feature: Propozycję najbliższego budynku
     *   można wybrać albo odrzucić
     *
     * Wymagania: US6
     */
    @Test
    fun passesChosenBuilding() {
        val route = finished(PlaceChoice.Chosen(a1)).reportFormRoute()
        assertEquals(route(symbol = "A-1", name = "Gmach Główny"), route)
    }

    /**
     * Wiersz: C1, „Poza budynkiem” → C2 bez budynku i piętra.
     * Scenariusz (przykład: odrzuci podpowiedź budynku): budynki-bez-szczegolow.feature: Propozycję najbliższego
     *   budynku można wybrać albo odrzucić
     *
     * Wymagania: BR-G4
     */
    @Test
    fun passesOutsidePlace() {
        val route = finished(PlaceChoice.Outside).reportFormRoute()
        assertEquals(route(symbol = null, name = null), route)
    }

    /** Wiersz: C1, „Czy to budynek A-1?” → „Dalej” czeka na decyzję. Wymagania: US6.2 */
    @Test
    fun hidesNextBeforeDecision() {
        assertNull(finished(PlaceChoice.Locating).reportFormRoute())
        assertNull(finished(PlaceChoice.Suggested(BuildingHint(a1, 3.0, isInside = false))).reportFormRoute())
        assertNull(MeasureUiState.Searching.reportFormRoute())
    }

    /**
     * Przekazuje skorygowany punkt do zgłoszenia z oznaczeniem korekty ręcznej w budynku podstawowym.
     * Scenariusz (przykład: w budynku B-8): budynki-bez-szczegolow.feature: Korekta punktu na mapie w każdym budynku
     *   i poza budynkiem
     *
     * Wymagania: US6.4, BR-G2
     */
    @Test
    fun passesCorrectedBasic() {
        assertCorrected(PlaceChoice.Chosen(a1.copy(symbol = "B-8", name = null)))
    }

    /**
     * Przekazuje skorygowany punkt do zgłoszenia z oznaczeniem korekty ręcznej w budynku szczegółowym.
     * Scenariusz (przykład: w budynku szczegółowym A-1): budynki-bez-szczegolow.feature: Korekta punktu na mapie
     *   w każdym budynku i poza budynkiem
     *
     * Wymagania: US6.4, BR-G2
     */
    @Test
    fun passesCorrectedDetailed() {
        assertCorrected(PlaceChoice.Chosen(a1))
    }

    @Test
    fun passesFloorAndMovedPoint() {
        val moved = GeoPoint(longitude = 17.06215, latitude = 51.10790)
        val route =
            checkNotNull(finished(PlaceChoice.Chosen(a1)).copy(corrected = moved, floorId = "P1").reportFormRoute())
        val form = route.measuredForm()

        assertEquals(ReportFloor.Planned("P1"), form.floor)
        assertEquals(moved, form.place.location)
        assertEquals(true, form.place.isManualCorrection)
    }

    /**
     * Przekazuje skorygowany punkt do zgłoszenia z oznaczeniem korekty ręcznej poza budynkiem.
     * Scenariusz (przykład: na chodniku przed wejściem głównym A-1): budynki-bez-szczegolow.feature: Korekta punktu
     *   na mapie w każdym budynku i poza budynkiem
     *
     * Wymagania: US6.4, BR-G2
     */
    @Test
    fun passesCorrectedOutside() {
        assertCorrected(PlaceChoice.Outside)
    }

    private fun assertCorrected(choice: PlaceChoice) {
        val moved = GeoPoint(longitude = 17.06215, latitude = 51.10790)
        val place = finished(choice).copy(corrected = moved).reportFormRoute()?.place()
        val marked = place?.location to place?.isManualCorrection
        assertEquals(moved to true, marked, "skorygowany punkt z korektą ręczną")
    }

    /** Wiersz: C1 bez korekty → miejsce ze średnią z pomiaru, bez oznaczenia „korekta ręczna”. Wymagania: US6.4 */
    @Test
    fun passesAverageWithoutCorrection() {
        val place = finished(PlaceChoice.Outside).reportFormRoute()?.place()
        assertEquals(point to false, place?.location to place?.isManualCorrection)
    }

    /** Miejsce z trasy do C2 ma budynek z nazwą. Wymagania: US7.4 */
    @Test
    fun readsPlaceFromRoute() {
        val place = route(symbol = "A-1", name = "Gmach Główny").place()
        assertEquals(A1.copy(buildingName = "Gmach Główny"), place)
    }
}
