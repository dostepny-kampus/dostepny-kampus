/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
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
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.path.PathSigns
import io.github.dostepnykampus.feature.map.plan.SIGN_PLAN
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Odsłanianie znaku z pinezką nad arkuszem od dołu i utrzymanie widoku po zamknięciu.
 *
 * Wymagania: US1.4, US1.5, US2.1, US16.1, NFR-56
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class MapSignRevealTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var move: CameraTransition
    private var idle: (MapCamera) -> Unit = {}
    private var touch: (TouchSign, String) -> Unit = { _, _ -> }

    // Scenariusz: przegladanie-mapy.feature: Znak z pinezką zasłonięty przez arkusz od dołu przesuwa się nad arkusz
    @Test
    fun revealsCoveredSignsAndKeepsViewOnClose() {
        start()
        for ((sign, id, point) in listOf(
            Triple(TouchSign.BARRIER, "z1", P0),
            Triple(TouchSign.ENTRANCE, "node/1", P0),
            Triple(TouchSign.PLAN, "wc", GeoPoint(longitude = 0.5, latitude = 0.5)),
            Triple(TouchSign.REMARK, "s-1", P0),
            Triple(TouchSign.RAMP, "p-1", P0),
        )) {
            val startCam = MapCamera(center = point.shiftedNorth(260.0), zoom = 19.0)
            compose.runOnIdle { idle(startCam) }
            compose.runOnIdle { touch(sign, id) }
            compose.waitForIdle()
            val moved = move.camera
            assertEquals("EASE $sign", CameraMotion.EASE, move.motion)
            assertEquals("Zoom $sign", startCam.zoom to startCam.center.longitude, moved.zoom to moved.center.longitude)
            assertTrue("W górę $sign", moved.center.latitude < startCam.center.latitude)
            compose.runOnIdle { idle(moved) }
            compose.onNodeWithText("Zamknij").performClick()
            assertEquals("Koniec $sign", moved to CameraMotion.NONE, move.camera to move.motion)
        }
        val topCam = MapCamera(center = P0.shiftedNorth(-120.0), zoom = 19.0)
        compose.runOnIdle { idle(topCam) }
        compose.runOnIdle { touch(TouchSign.BARRIER, "z1") }
        compose.runOnIdle { assertEquals("Widoczny znak ruszył kamerę", topCam, move.camera) }
    }

    private fun start() {
        val entrance = entranceFeature("C-13", "node/1", """"entrance":"yes","wheelchair":"yes"""")
        val barrier =
            AcceptedBarrier(
                id = "z1",
                location = P0,
                severity = Severity.HINDRANCE,
                type = BarrierType.THRESHOLD,
                buildingSymbol = "C-13",
                verifiedAt = null,
            )
        val net = PathNetwork(listOf(AccessiblePath("s-1", listOf(P0, P0), "K")), listOf(Ramp("p-1", P0)))
        val vm =
            CampusMapViewModel(
                repository = unitSquareCatalog(symbol = "C-13", entrances = listOf(entrance)),
                networkStatus = { flowOf(true) },
                mapListChoice = TestMapListChoice(),
                computeContext = UnconfinedTestDispatcher(),
                geometry = ::campusMapData,
                server = NO_SERVER.copy(barriers = { listOf(barrier) }, paths = { net }),
            )
        val fake =
            CampusMapView { _: CampusMapData, _, m, _, _, _, i, _, t, _: Modifier ->
                move = m
                idle = i
                touch = t
            }
        val uiState = vm.uiState
        compose.setContent {
            val state by uiState.collectAsState()
            DostepnyKampusTheme {
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    mapView = fake,
                    plan = SIGN_PLAN,
                )
            }
        }
        compose.waitUntil { uiState.value.run { barriers.isNotEmpty() && pathSigns != PathSigns() && mapData != null } }
    }
}

private val P0 = GeoPoint(longitude = 0.0, latitude = 0.0)
