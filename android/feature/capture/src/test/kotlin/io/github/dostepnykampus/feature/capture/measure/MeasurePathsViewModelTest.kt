/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.map.framePaths
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.submission.Severity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** Ścieżki dostosowane dla mapy korekty C1 z tego samego źródła co mapa V1. Wymagania: US1.4 */
@OptIn(ExperimentalCoroutinesApi::class)
class MeasurePathsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private var accepted = emptyList<AcceptedBarrier>()
    private val viewModel by lazy { MeasurePathsViewModel(source = { NETWORK }, barriers = { accepted }) }

    @BeforeEach
    fun main() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun reset() {
        Dispatchers.resetMain()
    }

    /** Mapa korekty dostaje odcinki ze źródła ścieżek dostosowanych. Wymagania: US1.4 */
    @Test
    fun loadsCampusPaths() =
        runTest(dispatcher) {
            val model = viewModel
            runCurrent()
            assertEquals(framePaths(NETWORK), model.paths.value, "odcinki ścieżek dla mapy")
        }

    /** Odcinek z przyjętą „Blokadą” poza budynkiem jest na mapie zablokowany. Wymagania: US1.3, US1.4 */
    @Test
    fun marksBlockedPaths() =
        runTest(dispatcher) {
            accepted = listOf(BLOCKING)
            val model = viewModel
            runCurrent()
            assertEquals(framePaths(NETWORK, blocked = setOf("s1")), model.paths.value, "odcinek zablokowany")
        }

    /** Przed odpowiedzią źródła mapa nie ma ścieżek. Wymagania: NFR-11 */
    @Test
    fun startsWithoutPaths() {
        assertEquals(framePaths(PathNetwork.EMPTY), viewModel.paths.value, "bez ścieżek przed odpowiedzią")
    }

    private companion object {
        val START = GeoPoint(longitude = 17.05, latitude = 51.10)
        val BLOCKING =
            AcceptedBarrier(
                id = "b1",
                location = START,
                severity = Severity.BLOCKING,
                type = null,
                buildingSymbol = null,
                verifiedAt = null,
            )
        val NETWORK =
            PathNetwork(
                paths =
                    listOf(
                        AccessiblePath(
                            id = "s1",
                            line =
                                listOf(
                                    START,
                                    GeoPoint(longitude = 17.06, latitude = 51.11),
                                ),
                        ),
                    ),
                ramps = emptyList(),
            )
    }
}
