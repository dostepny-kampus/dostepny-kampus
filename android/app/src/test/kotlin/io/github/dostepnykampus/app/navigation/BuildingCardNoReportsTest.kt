/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.dostepnykampus.app.EXPAND_HANDLE
import io.github.dostepnykampus.app.sheetHandle
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.camera.MapCamera
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/**
 * Karta budynku bez zgłoszeń przyjętych otwarta z mapy V1, gdy telefon ma dane o barierach innych budynków:
 * stan pusty mówi, że nikt jeszcze nie zgłosił sprawdzonej bariery, a nie że barier nie ma.
 *
 * Wymagania: US2.4, BR-6
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp")
class BuildingCardNoReportsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = TwoBuildingsApp(mapBarriers = listOf(BARRIER), accepted = SyncedBarriers)

    /**
     * Wiersz: V1 z danymi o barierach, dotknięcie budynku A-4 bez zgłoszeń przyjętych → karta A-4 z „Brak zgłoszonych
     *   barier” i zdaniem, kiedy bariera się pojawi; żadnego zdania, że barier nie ma.
     * Scenariusz: przegladanie-mapy.feature: Karta budynku bez zgłoszeń przyjętych nie sugeruje braku barier
     *
     * Wymagania: US2.4, BR-6
     */
    @Test
    fun saysNobodyReportedYet() {
        startApp()
        compose.runOnUiThread { app.onBuildings(listOf("A-4")) }
        compose.waitUntil("niska karta budynku A-4", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(sheetHandle(isExpanded = false)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(EXPAND_HANDLE).performClick()
        compose.waitUntil("rozwinięta karta z grupą barier", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(hasText(EMPTY_TITLE)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Bariery w budynku").performScrollTo().assertExists("grupa barier na karcie")
        compose.onNodeWithText(EMPTY_TITLE).performScrollTo().assertExists("nagłówek stanu pustego")
        compose.onNodeWithText(EMPTY_SENTENCE).performScrollTo().assertExists("zdanie: nikt jeszcze nie zgłosił")
        val noBarriers = listOf("nie ma barier", "Brak barier", "bez barier")
        noBarriers.forEach { phrase ->
            val matcher = hasText(phrase, substring = true, ignoreCase = true)
            val nodes = compose.onAllNodes(matcher).fetchSemanticsNodes()
            assertTrue("karta nie mówi „$phrase”", nodes.isEmpty())
        }
    }

    private fun startApp() {
        compose.setContent { app.Content() }
        compose.waitUntil("widok mapy i bariery gotowe", timeoutMillis = WAIT_MS) {
            app.onIdle != null && app.mapModel.uiState.value.barriers.isNotEmpty()
        }
        compose.runOnUiThread { app.onIdle?.invoke(CAMERA) }
        compose.waitForIdle()
    }

    /** Zgłoszenia przyjęte pobrane z serwera: bariera A-1, A-4 bez zgłoszeń. */
    private object SyncedBarriers : AcceptedBarriers {
        override suspend fun barriers(): List<AcceptedBarrier> = listOf(BARRIER)

        override fun syncedAt(): Instant = Instant.EPOCH
    }


    private companion object {
        const val WAIT_MS = 5_000L
        const val EMPTY_TITLE = "Brak zgłoszonych barier"
        const val EMPTY_SENTENCE = "Bariera pojawi się tutaj, gdy ktoś ją zgłosi i zostanie sprawdzona."
        val CAMERA = MapCamera(center = GeoPoint(longitude = 17.0622, latitude = 51.1075), zoom = 18.5)
        val BARRIER =
            AcceptedBarrier(
                id = "b1",
                location = GeoPoint(longitude = 17.0619, latitude = 51.1073),
                severity = Severity.HINDRANCE,
                type = BarrierType.THRESHOLD,
                buildingSymbol = "A-1",
                verifiedAt = null,
            )
    }
}
