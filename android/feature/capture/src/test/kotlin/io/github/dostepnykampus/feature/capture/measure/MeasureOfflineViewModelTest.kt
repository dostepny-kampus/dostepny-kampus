/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import io.github.dostepnykampus.core.data.submission.sync.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MeasureOfflineViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val online = MutableStateFlow(true)
    private val status =
        MutableStateFlow(SyncStatus(submissions = 1, markers = 0, lastSyncedAt = SYNCED, isLastRunFailed = false))
    private val viewModel by lazy { MeasureOfflineViewModel(network = { online }, sync = { status }) }

    @BeforeEach
    fun main() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun reset() {
        Dispatchers.resetMain()
    }

    /** Bez internetu C1 dostaje chwilę ostatniej synchronizacji do linii „Bez internetu”. Wymagania: US9.1 */
    @Test
    fun reportsOfflineWithLastSync() =
        runTest(dispatcher) {
            backgroundScope.launch { viewModel.connection.collect {} }
            online.value = false
            runCurrent()
            val expected = MeasureConnection(isOnline = false, lastSyncedAt = SYNCED)
            assertEquals(expected, viewModel.connection.value, "bez internetu z ostatnią synchronizacją")
        }

    /** Po powrocie internetu linia znika. Wymagania: NFR-10 */
    @Test
    fun reportsOnlineAgain() =
        runTest(dispatcher) {
            backgroundScope.launch { viewModel.connection.collect {} }
            online.value = false
            runCurrent()
            online.value = true
            runCurrent()
            assertEquals(true, viewModel.connection.value.isOnline, "internet wrócił")
        }

    private companion object {
        val SYNCED: Instant = Instant.parse("2026-11-12T09:42:00Z")
    }
}
