/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.location

import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.location.PositionFix
import io.github.dostepnykampus.core.location.PositionSource
import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import kotlin.coroutines.EmptyCoroutineContext

/** Ustalanie bieżącej pozycji zgłoszenia szybkiego i budynku z katalogu. Wymagania: US4.1, NFR-27, BR-G2, US4.9 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuickLocationTest {
    private val dispatcher = StandardTestDispatcher()
    private val fixes = MutableSharedFlow<PositionFix>()
    private var source: Flow<PositionFix> = fixes
    private val locationOn = MutableStateFlow<Boolean?>(true)
    private var onGrounds = true
    private val lookup by lazy {
        val catalog = BuildingCatalogRepository(EmptyCoroutineContext) { CAMPUS }
        BuildingLookup(catalog = catalog, computeContext = dispatcher, isPointOnGrounds = { onGrounds })
    }

    @Test
    fun emitsLocatingUntilFirstAccurateFix() =
        runTest(dispatcher) {
            val seen = mutableListOf<QuickLocationLookup>()
            val job = backgroundScope.launch { updates().collect { seen += it } }
            runCurrent()
            assertEquals(listOf(QuickLocationLookup.Locating), seen, "czeka na pierwszy odczyt")
            fixes.emit(PositionFix(INSIDE_A1, accuracyMeters = 0.0, elapsedMillis = 0L))
            runCurrent()
            assertEquals(listOf(QuickLocationLookup.Locating), seen, "pomija odczyt bez dokładności")
            fixes.emit(PositionFix(INSIDE_A1, accuracyMeters = 6.0, elapsedMillis = 1L))
            runCurrent()
            val location =
                QuickLocation(point = INSIDE_A1, accuracyMeters = 6.0, isInBuilding = true, buildingSymbol = "A-1")
            val expected = QuickLocationLookup.Found(location)
            assertEquals(listOf(QuickLocationLookup.Locating, expected), seen, "budynek po pierwszym odczycie")
            job.cancel()
        }

    @Test
    fun leavesBuildingEmptyOutsideContour() =
        runTest(dispatcher) {
            val seen = mutableListOf<QuickLocationLookup>()
            val job = backgroundScope.launch { updates().collect { seen += it } }
            runCurrent()
            fixes.emit(PositionFix(OUTSIDE_CONTOUR, accuracyMeters = 8.0, elapsedMillis = 1L))
            runCurrent()
            val found = seen.last() as QuickLocationLookup.Found
            assertFalse(found.location.isInBuilding, "punkt poza konturem")
            assertNull(found.location.buildingSymbol, "brak symbolu poza konturem")
            assertEquals(OUTSIDE_CONTOUR, found.location.point, "zachowany punkt odczytu")
            assertEquals(8.0, found.location.accuracyMeters, "zachowana dokładność")
            job.cancel()
        }

    @Test
    fun returnsOutsideWhenOffCampusGrounds() =
        runTest(dispatcher) {
            onGrounds = false
            val seen = mutableListOf<QuickLocationLookup>()
            val job = backgroundScope.launch { updates().collect { seen += it } }
            runCurrent()
            fixes.emit(PositionFix(OUTSIDE_CONTOUR, accuracyMeters = 5.0, elapsedMillis = 1L))
            runCurrent()
            assertEquals(listOf(QuickLocationLookup.Locating, QuickLocationLookup.Outside), seen, "poza terenem")
            job.cancel()
        }

    @Test
    fun reportsLostWhenLocationDisabledOrPermissionDenied() =
        runTest(dispatcher) {
            locationOn.value = false
            val seen = mutableListOf<QuickLocationLookup>()
            val job = backgroundScope.launch { updates().collect { seen += it } }
            runCurrent()
            assertEquals(listOf(QuickLocationLookup.Lost), seen, "wyłączona lokalizacja daje brak pozycji")
            source = flow { throw SecurityException("brak zgody") }
            locationOn.value = true
            runCurrent()
            val expected = listOf(QuickLocationLookup.Lost, QuickLocationLookup.Locating, QuickLocationLookup.Lost)
            assertEquals(expected, seen, "błąd uprawnień daje brak pozycji")
            job.cancel()
        }

    @Test
    fun findsEntranceById() =
        runTest(dispatcher) {
            val entrance = requireNotNull(lookup.entrance("node/6")) { "wejście istnieje w katalogu" }
            assertEquals("A-1", entrance.buildingSymbol, "symbol budynku wejścia")
            assertNull(lookup.entrance("node/brak"), "brak nieznanego wejścia")
        }

    private fun updates(): Flow<QuickLocationLookup> =
        quickLocationUpdates(PositionSource { source }, locationOn, lookup)

    private companion object {
        val INSIDE_A1 = GeoPoint(longitude = 17.0605, latitude = 51.1105)
        val OUTSIDE_CONTOUR = GeoPoint(longitude = 17.059, latitude = 51.109)
        const val CAMPUS =
            """{"type":"FeatureCollection","attribution":"© OpenStreetMap","features":[""" +
                """{"type":"Feature","properties":{"kind":"building","symbols":["A-1"],"name":"A-1",""" +
                """"osm_id":"way/A-1"},"geometry":{"type":"Polygon","coordinates":[[[17.06,51.11],""" +
                """[17.061,51.11],[17.061,51.111],[17.06,51.111],[17.06,51.11]]]}},""" +
                """{"type":"Feature","properties":{"kind":"entrance","symbols":["A-1"],"osm_id":"node/6",""" +
                """"entrance":"yes","ref":"G"},"geometry":{"type":"Point","coordinates":[17.06,51.11]}}]}"""
    }
}
