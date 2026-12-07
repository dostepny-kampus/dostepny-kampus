/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import io.github.dostepnykampus.core.map.framePaths
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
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
    private val viewModel by lazy { MeasurePathsViewModel(source = { NETWORK }) }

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

    /** Przed odpowiedzią źródła mapa nie ma ścieżek. Wymagania: NFR-11 */
    @Test
    fun startsWithoutPaths() {
        assertEquals(framePaths(PathNetwork.EMPTY), viewModel.paths.value, "bez ścieżek przed odpowiedzią")
    }

    private companion object {
        val NETWORK =
            PathNetwork(
                paths =
                    listOf(
                        AccessiblePath(
                            id = "s1",
                            line =
                                listOf(
                                    GeoPoint(longitude = 17.05, latitude = 51.10),
                                    GeoPoint(longitude = 17.06, latitude = 51.11),
                                ),
                        ),
                    ),
                ramps = emptyList(),
            )
    }
}
