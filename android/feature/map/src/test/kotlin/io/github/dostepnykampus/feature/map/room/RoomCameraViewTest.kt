/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.room

import androidx.activity.ComponentActivity
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.camera.CameraView
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapInset
import io.github.dostepnykampus.feature.map.camera.choice.PlanTouchMove
import io.github.dostepnykampus.feature.map.camera.choice.ShownCamera
import io.github.dostepnykampus.feature.map.camera.rememberCameraView
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.plan.MapPanel
import io.github.dostepnykampus.feature.map.room.RoomCardFixtures.FOUND
import io.github.dostepnykampus.feature.map.room.RoomCardFixtures.VIA_LIFT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Zamknięcie karty, dotknięcie sali i znaku planu bez zbędnego ruchu mapy. Wymagania: US18.1, US16.1, NFR-56 */
@RunWith(RobolectricTestRunner::class)
class RoomCameraViewTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shown = ShownCamera()

    @Test
    fun keepsRoomCameraWhenCardCloses() {
        val focus =
            MapFocus.Building(symbol = FOUND.building, command = 1L, floor = FOUND.floor.id, room = FOUND.room.id)
        val target = MapCamera(center = FOUND.room.labelPoint, zoom = 19.0)
        val open = mutableStateOf(true)
        var shown: MapCamera? = null
        compose.setContent {
            val view =
                rememberCameraView(
                    focus = focus.takeIf { open.value },
                    layers = null,
                    roomCamera = target.takeIf { open.value },
                )
            SideEffect { shown = view.camera }
        }

        compose.runOnIdle { open.value = false }
        compose.runOnIdle { assertEquals("Kamera zostaje nad salą po zamknięciu", target, shown) }
    }

    /**
     * Nowy widok sali przy tym samym poleceniu po wykonaniu poprzedniego (obrót przy otwartej karcie) → mapa idzie
     * do nowego widoku. Wymagania: N7, NFR-22, US18.1
     */
    @Test
    fun followsNewRoomCameraForSameCommand() {
        val focus =
            MapFocus.Building(symbol = FOUND.building, command = 1L, floor = FOUND.floor.id, room = FOUND.room.id)
        val before = MapCamera(center = FOUND.room.labelPoint, zoom = 19.0)
        val after = before.copy(zoom = 18.0)
        val target = mutableStateOf(before)
        lateinit var view: CameraView
        compose.setContent { view = rememberCameraView(focus = focus, layers = null, roomCamera = target.value) }

        compose.runOnIdle { view.move(before) }
        compose.runOnIdle { target.value = after }
        compose.runOnIdle { assertEquals("Mapa została przy widoku sprzed obrotu", after, view.camera) }
    }

    /** Karta dotkniętej sali otwarta chwilę po dotknięciu, gdy czeka na drogę, zostawia powiększenie i obraz. */
    @Test
    fun keepsPictureForLateCard() {
        val idle = MapCamera(center = GeoPoint(longitude = 17.05, latitude = 51.11), zoom = 20.5)
        val focus =
            MapFocus.Building(symbol = FOUND.building, command = 1L, floor = FOUND.floor.id, room = FOUND.room.id)
        val room = mutableStateOf<OpenRoom?>(null)
        val cover = mutableIntStateOf(0)
        lateinit var view: RoomView
        compose.setContent {
            view =
                rememberRoomView(
                    shown = shown,
                    scene = RoomScene(room = room.value, isOnMap = true, plan = null),
                    focus = focus.takeIf { room.value != null },
                    panel =
                        MapPanel(cover = cover.intValue, wayCover = cover.intValue.takeIf { room.value != null } ?: 0),
                    height = 2000,
                )
        }

        compose.runOnIdle {
            shown.rest(idle)
            view.tapped {}(FOUND)
            cover.intValue = 1
        }
        compose.runOnIdle {
            room.value = OpenRoom(card = RoomCard(found = FOUND, way = VIA_LIFT), onClose = {}, onStep = {})
            cover.intValue = 600
        }
        compose.runOnIdle {
            val camera = view.camera
            assertEquals("Powiększenie się zmieniło", idle.zoom, camera?.zoom ?: 0.0, 1e-9)
            assertEquals("Mapa ruszyła w bok", idle.center.longitude, camera?.run { center.longitude } ?: 0.0, 1e-9)
        }
    }

    /**
     * Obrót przy otwartej karcie sali: mapa niska i szeroka, karta z boku zamiast od dołu → kamera liczy salę od nowa
     * w odkrytej części nowego okna, a nie z wysokością karty od dołu sprzed obrotu. Wymagania: N7, NFR-22, US18.1
     */
    @Test
    fun placesRoomAgainAfterWindowChange() {
        val focus =
            MapFocus.Building(symbol = FOUND.building, command = 1L, floor = FOUND.floor.id, room = FOUND.room.id)
        val open = OpenRoom(card = RoomCard(found = FOUND, way = VIA_LIFT), onClose = {}, onStep = {})
        val isLandscape = mutableStateOf(false)
        lateinit var view: RoomView
        compose.setContent {
            val wide = isLandscape.value
            view =
                rememberRoomView(
                    shown = shown,
                    scene = RoomScene(room = open, isOnMap = true, plan = null, width = if (wide) 2400 else 1080),
                    focus = focus,
                    panel = MapPanel(cover = if (wide) 0 else 1200, wayCover = if (wide) 0 else 1200),
                    height = if (wide) 1080 else 2400,
                )
        }
        val portrait = compose.runOnIdle { view.roomCamera }

        compose.runOnIdle { isLandscape.value = true }
        compose.runOnIdle {
            assertEquals("Karta od dołu sprzed obrotu w dopełnieniu kamery", 0, view.cover)
            assertNotEquals("Kamera sali z oknem sprzed obrotu", portrait, view.roomCamera)
        }
    }

    /** Arkusz znaku planu, który nie zasłania znaku, zostawia widok i dopełnienie kamery sprzed dotknięcia. */
    @Test
    fun keepsPictureForPlanSign() {
        val idle = MapCamera(center = FOUND.room.labelPoint, zoom = 19.0)
        val inset = MapInset(top = 120.0)
        val plan =
            ShownPlan(
                building = FOUND.building,
                floors = listOf(FOUND.floor),
                floor = FOUND.floor.id,
                rooms =
                    mapOf(
                        FOUND.floor.id to
                            RoomList(source = "PWr", floorOutline = FOUND.room.geometry, rooms = listOf(FOUND.room)),
                    ),
            )
        val sign = mutableStateOf<String?>(null)
        lateinit var view: RoomView
        compose.setContent {
            view =
                rememberRoomView(
                    shown = shown,
                    scene = RoomScene(room = null, isOnMap = false, plan = plan, sign = sign.value),
                    focus = null,
                    panel = MapPanel(cover = if (sign.value != null) 300 else 0),
                    height = 2000,
                )
        }

        compose.runOnIdle {
            shown.keep(shown = idle, inset = inset)
            sign.value = FOUND.room.id
        }
        compose.runOnIdle {
            assertEquals("Kamera ruszyła po dotknięciu znaku", idle, view.signCamera)
            assertEquals("Kamera dostała ruch", PlanTouchMove.STAY, view.touchMove)
            assertEquals("Dopełnienie kamery się zmieniło", inset, view.heldInset)
            assertNull("Znak planu zmienił kamerę sali", view.roomCamera)
        }
    }
}
