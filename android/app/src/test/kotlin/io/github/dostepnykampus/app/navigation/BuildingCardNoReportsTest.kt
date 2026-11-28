/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import io.github.dostepnykampus.app.AppShell
import io.github.dostepnykampus.app.TestMapListChoice
import io.github.dostepnykampus.app.TestRoles
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.data.building.ServerEntrances
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.data.server.ServerBuildings
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.CampusMapViewModel
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.campus.MapServer
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.entrance.BuildingEntrancesViewModel
import io.github.dostepnykampus.feature.map.entrance.EntranceLiftViewModel
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import io.github.dostepnykampus.feature.map.plan.MapPlanViewModel
import io.github.dostepnykampus.feature.map.room.RoomCardViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.coroutines.EmptyCoroutineContext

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
        CampusMapView { _, _, _, _, _, idle, touch, _, modifier: Modifier ->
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
        compose.waitUntil("karta budynku A-4", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(hasText(EMPTY_TITLE)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Bariery w budynku").performScrollTo().assertExists("grupa barier na karcie")
        compose.onNodeWithText(EMPTY_TITLE).performScrollTo().assertExists("nagłówek stanu pustego")
        compose.onNodeWithText(EMPTY_SENTENCE).performScrollTo().assertExists("zdanie: nikt jeszcze nie zgłosił")
        val noBarriers = listOf("nie ma barier", "Brak barier", "bez barier")
        noBarriers.forEach { phrase ->
            val nodes = compose.onAllNodes(hasText(phrase, substring = true, ignoreCase = true)).fetchSemanticsNodes()
            assertTrue("karta nie mówi „$phrase”", nodes.isEmpty())
        }
    }

    private fun startApp() {
        val repo =
            BuildingCatalogRepository(
                ioContext = EmptyCoroutineContext,
                listBuildings = { ServerReply.Ok(SERVER_BUILDINGS) },
                readGeoJson = { GEOJSON },
            )
        val server =
            MapServer(barriers = { listOf(BARRIER) }, rooms = { ServerReply.Ok(emptyList()) }, paths = { emptyList() })
        compose.setContent {
            mapModel =
                remember {
                    CampusMapViewModel(
                        repository = repo,
                        networkStatus = { flowOf(true) },
                        mapListChoice = TestMapListChoice(),
                        computeContext = UnconfinedTestDispatcher(),
                        geometry = ::campusMapData,
                        server = server,
                    )
                }
            val entrances = remember { ServerEntrances { emptyList() } }
            val barriers = remember { AcceptedBarriers { emptyList() } }
            val planModel =
                remember {
                    MapPlanViewModel(repository = repo, plans = NoPlans, entrances = entrances, barriers = barriers)
                }
            val entrModel = remember { BuildingEntrancesViewModel(entrances) }
            val liftModel = remember { EntranceLiftViewModel(NoPlans) }
            val roomModel = remember { RoomCardViewModel(plans = NoPlans, entrances = entrances, barriers = barriers) }
            DostepnyKampusTheme {
                AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) { route ->
                    if (route is MapRoute) {
                        HiltMapScreen(
                            focus = route.focus,
                            viewModel = mapModel,
                            planViewModel = planModel,
                            entrancesViewModel = entrModel,
                            liftViewModel = liftModel,
                            mapView = fakeMap,
                            roomViewModel = roomModel,
                        )
                    }
                }
            }
        }
        compose.waitUntil("widok mapy i bariery gotowe", timeoutMillis = WAIT_MS) {
            onIdle != null && mapModel.uiState.value.barriers.isNotEmpty()
        }
        compose.runOnUiThread { onIdle?.invoke(CAMERA) }
        compose.waitForIdle()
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
        val SERVER_BUILDINGS =
            ServerBuildings(
                source = "Politechnika Wrocławska",
                buildings =
                    listOf(
                        building(symbol = "A-1", west = 17.0615, east = 17.0623),
                        building(symbol = "A-4", west = 17.0625, east = 17.0629),
                    ),
                detailed = emptySet(),
            )
        const val GEOJSON =
            """{"type":"FeatureCollection","attribution":"© OSM","features":[""" +
                """{"type":"Feature","properties":{"kind":"building","symbols":["A-1"],"osm_id":"way/a1"},""" +
                """"geometry":{"type":"Polygon","coordinates":[[[17.0615,51.1073],[17.0623,51.1073],""" +
                """[17.0623,51.1077],[17.0615,51.1077],[17.0615,51.1073]]]}},""" +
                """{"type":"Feature","properties":{"kind":"building","symbols":["A-4"],"osm_id":"way/a4"},""" +
                """"geometry":{"type":"Polygon","coordinates":[[[17.0625,51.1073],[17.0629,51.1073],""" +
                """[17.0629,51.1077],[17.0625,51.1077],[17.0625,51.1073]]]}}]}"""

        fun building(symbol: String, west: Double, east: Double): Building {
            val pts = listOf(west to 51.1073, east to 51.1073, east to 51.1077, west to 51.1077, west to 51.1073)
            val outline = GeoPolygon(listOf(pts.map { (lon, lat) -> GeoPoint(longitude = lon, latitude = lat) }))
            return Building(symbol = symbol, name = null, outline = outline)
        }
    }
}
