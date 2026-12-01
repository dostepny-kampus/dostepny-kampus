/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.camera.CameraMotion
import io.github.dostepnykampus.feature.map.camera.CameraTransition
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.camera.shiftedNorth
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.NO_SERVER
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.path.PathSigns
import io.github.dostepnykampus.feature.map.plan.SIGN_PLAN
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.coroutines.EmptyCoroutineContext

/** Dotknięcie znaku bariery na mapie V1 otwiera arkusz bariery, na widoku zastępczym mapy. Wymagania: US1.5, NFR-17 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class MapBarrierTouchTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()
    private var touchBarrier: (String) -> Unit = {}
    private var touchSign: (TouchSign, String) -> Unit = { _, _ -> }
    private var touchBuildings: (List<String>) -> Unit = {}
    private var marked: String? = null
    private lateinit var move: CameraTransition
    private var idle: (MapCamera) -> Unit = {}
    private val fakeMap =
        CampusMapView { _: CampusMapData, sel, transition, _, _, _, onIdle, onBuildings, onSign, _: Modifier ->
            marked = sel.barrier
            move = transition
            idle = onIdle
            touchBuildings = onBuildings
            touchSign = onSign
            touchBarrier = { onSign(TouchSign.BARRIER, it) }
        }
    private val repository =
        BuildingCatalogRepository(ioContext = EmptyCoroutineContext) {
            val features =
                listOf("C-13" to 0, "C-14" to 2).joinToString(separator = ",") { (symbol, west) ->
                    """{"type":"Feature","properties":{"kind":"building","symbols":["$symbol"]},"geometry":""" +
                        """{"type":"Polygon","coordinates":[[[$west,0],[${west + 1},0],[${west + 1},1],[$west,0]]]}}"""
                }
            """{"type":"FeatureCollection","attribution":"© OpenStreetMap contributors","features":[$features]}"""
        }

    /**
     * Wiersz: okno niskie i wąskie, 560 × 360 dp → arkusz bariery na całym ekranie, bez przycisków mapy i pola
     *   wyszukiwania; „Zamknij” wraca do mapy.
     *
     * Wymagania: NFR-19, NFR-20, NFR-22
     */
    @Test
    @Config(qualifiers = "w560dp-h360dp-xhdpi")
    fun coversMapInLowNarrowWindow() {
        start()
        compose.runOnIdle { touchBarrier("z1") }

        compose.onNodeWithText("Próg").assertExists()
        compose.onNodeWithContentDescription("Powiększ").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNodeWithText("Zamknij").performClick()
        compose.onNodeWithText("Próg").assertDoesNotExist()
        compose.onNodeWithContentDescription("Powiększ").assertExists()
    }

    /** Wiersz: V1, dotknięcie znaku bariery otwiera arkusz bariery; „Zamknij” wraca do samej mapy. Wymagania: US1.5 */
    @Test
    fun opensSheetOnTouch() {
        start()
        compose.runOnIdle { touchBarrier("z1") }

        compose.onNodeWithText("Próg").assertExists()
        compose.onNodeWithText("Budynek C-13").assertExists()
        compose.onNodeWithText("Zamknij").performClick()
        compose.onNodeWithText("Próg").assertDoesNotExist()
    }

    /**
     * Wiersz: V1, „Wstecz” przy otwartym arkuszu bariery zamyka arkusz i zdejmuje wyróżnienie znaku.
     *
     * Wymagania: US1.5
     */
    @Test
    fun closesSheetOnBack() {
        start()
        compose.runOnIdle { touchBarrier("z1") }
        compose.onNodeWithText("Próg").assertExists()
        compose.runOnIdle { assertEquals("z1", marked) }
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("Próg").assertDoesNotExist()
        compose.runOnIdle { assertEquals(null, marked) }
    }

    /**
     * Wiersz: arkusz bariery, wiersz budynku otwiera V2 budynku bariery i zamyka arkusz (PW-5).
     * Scenariusz (częściowo, przykład: dotknie znaku bariery przy budynku A-1): przegladanie-mapy.feature:
     *   Wiersz budynku w arkuszu otwiera kartę budynku bez przelotu mapy
     *
     * Wymagania: US1.5, US2.8
     */
    @Test
    fun opensBuildingFromSheet() {
        start()
        compose.runOnIdle { touchBarrier("z1") }
        compose.onNodeWithContentDescription("Budynek C-13").performClick()

        assertEquals(listOf("C-13"), opened)
        compose.onNodeWithText("Próg").assertDoesNotExist()
    }

    /** Wiersz: arkusz bariery i arkusz „Który budynek?” nie są otwarte jednocześnie. Wymagania: US1.5 */
    @Test
    fun opensOneSheetAtATime() {
        start()
        compose.runOnIdle { touchBuildings(listOf("C-13", "C-14")) }
        compose.onNodeWithText("Który budynek?").assertExists()
        compose.runOnIdle { touchBarrier("z1") }
        compose.onNodeWithText("Który budynek?").assertDoesNotExist()
        compose.onNodeWithText("Próg").assertExists()
        compose.runOnIdle { touchBuildings(emptyList()) }

        compose.onNodeWithText("Próg").assertDoesNotExist()
    }

    /** „Wstecz” przy otwartym arkuszu „Który budynek?” zamyka arkusz, a mapa zostaje. Wymagania: US2, NFR-15 */
    @Test
    fun closesChoiceOnBack() {
        start()
        compose.runOnIdle { touchBuildings(listOf("C-13", "C-14")) }
        compose.onNodeWithText("Który budynek?").assertExists()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("Który budynek?").assertDoesNotExist()
        compose.runOnIdle { assertFalse(compose.activity.isFinishing) }
    }

    /**
     * Wiersz: arkusz znaku podnosi zasłonięty znak nad arkusz bez zmiany powiększenia i zostawia widok po zamknięciu.
     * Scenariusz: przegladanie-mapy.feature: Znak z pinezką zasłonięty przez arkusz od dołu przesuwa się nad arkusz
     *
     * Wymagania: US1.4, US1.5, US2.1, US16.1, NFR-56
     */
    @Test
    fun revealsCoveredSignsAndKeeps() {
        val zero = GeoPoint(longitude = 0.0, latitude = 0.0)
        val entrance = entranceFeature(symbol = "C-13", id = "node/1", tags = """"entrance":"yes","wheelchair":"yes"""")
        val half = GeoPoint(longitude = 0.5, latitude = 0.5)
        val path = AccessiblePath(id = "s-1", line = listOf(zero, zero), remarks = "K")
        val net = PathNetwork(paths = listOf(path), ramps = listOf(Ramp(id = "p-1", location = half)))
        start(plan = SIGN_PLAN, paths = net, entrances = listOf(entrance))
        for ((sign, id, point) in listOf(
            Triple(TouchSign.BARRIER, "z1", half),
            Triple(TouchSign.ENTRANCE, "node/1", zero),
            Triple(TouchSign.PLAN, "wc", half),
            Triple(TouchSign.REMARK, "s-1", zero),
            Triple(TouchSign.RAMP, "p-1", half),
        )) {
            val startCam = MapCamera(center = point, zoom = 19.0).shiftedNorth(260.0)
            compose.runOnIdle { idle(startCam) }
            compose.runOnIdle { touchSign(sign, id) }
            compose.waitForIdle()
            val moved = move.camera
            assertEquals("EASE $sign", CameraMotion.EASE, move.motion)
            assertEquals("Zoom $sign", startCam.zoom to startCam.center.longitude, moved.zoom to moved.center.longitude)
            assertTrue("W górę $sign", moved.center.latitude < startCam.center.latitude)
            compose.runOnIdle { idle(moved) }
            compose.onNodeWithText("Zamknij").performClick()
            compose.waitForIdle()
            assertEquals("Koniec $sign", moved to CameraMotion.NONE, move.camera to move.motion)
        }
        val topCam = MapCamera(center = half, zoom = 19.0).shiftedNorth(-120.0)
        compose.runOnIdle { idle(topCam) }
        compose.runOnIdle { touchBarrier("z1") }
        compose.runOnIdle { assertEquals("Widoczny znak ruszył kamerę", topCam, move.camera) }
    }

    private fun start(
        plan: ShownPlan? = null,
        paths: PathNetwork = PathNetwork(paths = emptyList(), ramps = emptyList()),
        entrances: List<String> = emptyList(),
    ) {
        val catalog = if (entrances.isEmpty()) repository else unitSquareCatalog(symbol = "C-13", entrances = entrances)
        val viewModel =
            CampusMapViewModel(
                repository = catalog,
                networkStatus = { flowOf(true) },
                mapListChoice = TestMapListChoice(),
                computeContext = UnconfinedTestDispatcher(),
                geometry = ::campusMapData,
                server = NO_SERVER.copy(barriers = { listOf(THRESHOLD) }, paths = { paths }),
            )
        compose.setContent {
            val state by viewModel.uiState.collectAsState()
            DostepnyKampusTheme {
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = { opened += it },
                    mapView = fakeMap,
                    plan = plan,
                )
            }
        }
        val state = viewModel.uiState
        compose.waitUntil { state.value.barriers.isNotEmpty() }
        if (paths.paths.isNotEmpty()) compose.waitUntil { state.value.pathSigns != PathSigns() }
        compose.waitForIdle()
    }

    private companion object {
        val THRESHOLD =
            AcceptedBarrier(
                id = "z1",
                location = GeoPoint(longitude = 0.5, latitude = 0.5),
                severity = Severity.HINDRANCE,
                type = BarrierType.THRESHOLD,
                buildingSymbol = "C-13",
                verifiedAt = null,
            )
    }
}
