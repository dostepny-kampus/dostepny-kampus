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
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
    private var isOnGrounds = true
    private val lookup by lazy {
        val catalog = BuildingCatalogRepository(EmptyCoroutineContext) { campus() }
        BuildingLookup(catalog = catalog, computeContext = dispatcher, isPointOnGrounds = { isOnGrounds })
    }

    @Test
    fun emitsLocatingBeforeFix() =
        runTest(dispatcher) {
            val seen = collectUpdates()
            assertEquals(listOf(QuickLocationLookup.Locating), seen, "czeka na pierwszy odczyt")
            fixes.emit(PositionFix(INSIDE_D2, accuracyMeters = 0.0, elapsedMillis = 0L))
            runCurrent()
            assertEquals(listOf(QuickLocationLookup.Locating), seen, "pomija odczyt bez dokładności")
            fixes.emit(PositionFix(INSIDE_D2, accuracyMeters = 6.0, elapsedMillis = 1L))
            runCurrent()
            val location =
                QuickLocation(point = INSIDE_D2, accuracyMeters = 6.0, isInBuilding = true, buildingSymbol = "D-2")
            val expected = QuickLocationLookup.Found(location)
            assertEquals(listOf(QuickLocationLookup.Locating, expected), seen, "budynek po pierwszym odczycie")
        }

    @Test
    fun leavesBuildingNullOutside() =
        runTest(dispatcher) {
            val seen = collectUpdates()
            fixes.emit(PositionFix(OUTSIDE_CONTOUR, accuracyMeters = 8.0, elapsedMillis = 1L))
            runCurrent()
            val found = seen.last() as QuickLocationLookup.Found
            assertFalse(found.location.isInBuilding, "punkt poza konturem")
            assertNull(found.location.buildingSymbol, "brak symbolu poza konturem")
            assertEquals(OUTSIDE_CONTOUR, found.location.point, "zachowany punkt odczytu")
            assertEquals(8.0, found.location.accuracyMeters, "zachowana dokładność")
        }

    @Test
    fun returnsOutsideOffGrounds() =
        runTest(dispatcher) {
            isOnGrounds = false
            val seen = collectUpdates()
            fixes.emit(PositionFix(OUTSIDE_CONTOUR, accuracyMeters = 5.0, elapsedMillis = 1L))
            runCurrent()
            assertEquals(listOf(QuickLocationLookup.Locating, QuickLocationLookup.Outside), seen, "poza terenem")
        }

    @Test
    fun reportsLostOnOffOrDenied() =
        runTest(dispatcher) {
            locationOn.value = false
            val seen = collectUpdates()
            assertEquals(listOf(QuickLocationLookup.Lost), seen, "wyłączona lokalizacja daje brak pozycji")
            source = flow { throw SecurityException("brak zgody") }
            locationOn.value = true
            runCurrent()
            val expected = listOf(QuickLocationLookup.Lost, QuickLocationLookup.Locating, QuickLocationLookup.Lost)
            assertEquals(expected, seen, "błąd uprawnień daje brak pozycji")
        }

    @Test
    fun reportsLostAfterTimeout() =
        runTest(dispatcher) {
            val seen = collectUpdates()
            advanceTimeBy(FIRST_FIX_TIMEOUT_MS + 1)
            assertEquals(listOf(QuickLocationLookup.Locating, QuickLocationLookup.Lost), seen, "brak odczytu w 10 s")
        }

    @Test
    fun locatesChosenPoint() =
        runTest(dispatcher) {
            val found = lookup.locateQuick(INSIDE_D2, accuracyMeters = null) as QuickLocationLookup.Found
            assertEquals("D-2", found.location.buildingSymbol, "budynek z konturu wskazanego miejsca")
            assertNull(found.location.accuracyMeters, "miejsce z mapy bez dokładności")
        }

    @Test
    fun findsEntranceById() =
        runTest(dispatcher) {
            val entrance = requireNotNull(lookup.entrance("node/9")) { "wejście istnieje w katalogu" }
            assertEquals("D-2", entrance.buildingSymbol, "symbol budynku wejścia")
            assertNull(lookup.entrance("node/brak"), "brak nieznanego wejścia")
        }

    private fun TestScope.collectUpdates(): List<QuickLocationLookup> {
        val seen = mutableListOf<QuickLocationLookup>()
        backgroundScope.launch {
            quickLocationUpdates(PositionSource { source }, locationOn, lookup).collect { seen += it }
        }
        runCurrent()
        return seen
    }

    private fun campus(): String {
        val box = "[[17.05,51.10],[17.052,51.10],[17.052,51.102],[17.05,51.102],[17.05,51.10]]"
        val building =
            """{"type":"Feature","properties":{"kind":"building","symbols":["D-2"],"osm_id":"way/2"},""" +
                """"geometry":{"type":"Polygon","coordinates":[$box]}}"""
        val entrance =
            """{"type":"Feature","properties":{"kind":"entrance","symbols":["D-2"],"osm_id":"node/9"},""" +
                """"geometry":{"type":"Point","coordinates":[17.05,51.10]}}"""
        return """{"type":"FeatureCollection","attribution":"© PWr","features":[$building,$entrance]}"""
    }

    private companion object {
        val INSIDE_D2 = GeoPoint(longitude = 17.051, latitude = 51.101)
        const val FIRST_FIX_TIMEOUT_MS = 10_000L
        val OUTSIDE_CONTOUR = GeoPoint(longitude = 17.055, latitude = 51.105)
    }
}
