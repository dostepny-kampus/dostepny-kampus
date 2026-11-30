/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.dostepnykampus.app.AppShell
import io.github.dostepnykampus.app.EXPAND_HANDLE
import io.github.dostepnykampus.app.TestRoles
import io.github.dostepnykampus.app.sheetHandle
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.CampusMapViewModel
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.campus.MapServer
import io.github.dostepnykampus.feature.map.navigation.MapRoute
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

    private var onIdle: ((MapCamera) -> Unit)? = null
    private var onBuildings: (List<String>) -> Unit = {}
    private lateinit var mapModel: CampusMapViewModel
    private val fakeMap =
        CampusMapView { _, _, _, _, _, _, idle, touch, _, modifier: Modifier ->
            onIdle = idle
            onBuildings = touch
            Box(modifier)
        }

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
        compose.runOnUiThread { onBuildings(listOf("A-4")) }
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
        val repo = TwoBuildings.repository()
        val server =
            MapServer(
                barriers = { listOf(BARRIER) },
                rooms = { ServerReply.Ok(emptyList()) },
                paths = { PathNetwork.EMPTY },
            )
        compose.setContent {
            DostepnyKampusTheme {
                AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) { route ->
                    if (route is MapRoute) {
                        TestMapScreen(route = route, repo = repo, server = server, plans = NoPlans, mapView = fakeMap) {
                            mapModel = it
                        }
                    } else {
                        TestOtherScreen(route = route, repo = repo, barriers = SyncedBarriers)
                    }
                }
            }
        }
        compose.waitUntil("widok mapy i bariery gotowe", timeoutMillis = WAIT_MS) {
            val barriers = mapModel.uiState.value.barriers
            onIdle != null && barriers.isNotEmpty()
        }
        compose.runOnUiThread { onIdle?.invoke(CAMERA) }
        compose.waitForIdle()
    }

    /** Zgłoszenia przyjęte pobrane z serwera: bariera A-1, A-4 bez zgłoszeń. */
    private object SyncedBarriers : AcceptedBarriers {
        override suspend fun barriers(): List<AcceptedBarrier> = listOf(BARRIER)

        override fun syncedAt(): Instant = Instant.EPOCH
    }

    private object NoPlans : FloorPlans {
        override suspend fun download(symbol: String): Boolean = false

        override suspend fun floors(symbol: String): FloorList? = null

        override suspend fun rooms(symbol: String, floor: String): RoomList? = null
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
