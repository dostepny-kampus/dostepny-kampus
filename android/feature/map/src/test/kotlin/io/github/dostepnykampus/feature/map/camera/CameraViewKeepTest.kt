/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.scene.MapSceneState
import io.github.dostepnykampus.feature.map.scene.rememberMapSceneState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Widok po geście osoby nie przebudowuje ekranu mapy, a wraca po obrocie i powrocie. Wymagania: NFR-10, US1.1 */
@RunWith(RobolectricTestRunner::class)
class CameraViewKeepTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val idle = MapCamera(center = GeoPoint(longitude = 17.05, latitude = 51.11), zoom = 18.0)
    private val pressed = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.12), zoom = 17.0)

    @Test
    fun gestureDoesNotRecomposeScene() {
        var compositions = 0
        lateinit var state: MapSceneState
        compose.setContent {
            state =
                rememberMapSceneState(
                    layers = null,
                    catalog = null,
                    focus = null,
                    area = null,
                    cover = 0.dp,
                    size = SIZE,
                )
            compositions++
        }
        compose.runOnIdle {}
        val before = compositions

        compose.runOnIdle { state.keep(idle) }
        compose.runOnIdle {}

        assertEquals("Koniec gestu przebudował ekran mapy", before, compositions)
        assertEquals("Widok po geście nie jest dostępny dla elementów zależnych", idle, state.latest.value)
    }

    @Test
    fun buttonMoveRecomposesView() {
        lateinit var view: CameraView
        compose.setContent { view = rememberCameraView(focus = null, layers = null) }

        compose.runOnIdle { view.move(pressed) }

        compose.runOnIdle { assertEquals("Przycisk nie przesunął widoku", pressed, view.camera) }
    }

    @Test
    fun restoresViewAfterGesture() {
        val tester = StateRestorationTester(compose)
        lateinit var view: CameraView
        tester.setContent { view = rememberCameraView(focus = null, layers = null) }

        compose.runOnIdle { view.keep(idle) }
        tester.emulateSavedInstanceStateRestore()

        compose.runOnIdle { assertEquals("Widok po geście nie wrócił po obrocie", idle, view.camera) }
    }

    private companion object {
        val SIZE = IntSize(width = 1080, height = 2000)
    }
}
