/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.room

import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.shiftedNorth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Dotknięta sala zasłonięta kartą przesuwa się w górę tylko w pionie. Wymagania: US18.1, US2.8, NFR-56 */
class RoomRevealTest {
    /** Wiersz: dolny brzeg sali pod kartą staje 16 dp nad kartą, powiększenie zostaje. */
    @Test
    fun liftsRoomCoveredByCard() {
        val shown = VIEW.revealing(area = room(topDp = 150.0, bottomDp = 250.0), screen = SCREEN)

        assertEquals(VIEW.shiftedNorth(-216.0).center.latitude, shown.center.latitude, 1e-9, "Sala nie stoi nad kartą")
        assertEquals(VIEW.zoom, shown.zoom, "Powiększenie się zmieniło")
    }

    /** Wiersz: sala cała nad kartą i sala ucięta dolnym brzegiem ekranu nie ruszają mapy. */
    @Test
    fun keepsVisibleOrCutRoom() {
        val above = VIEW.revealing(area = room(topDp = -100.0, bottomDp = 0.0), screen = SCREEN)
        val cut = VIEW.revealing(area = room(topDp = 200.0, bottomDp = 600.0), screen = SCREEN)

        assertEquals(listOf(VIEW, VIEW), listOf(above, cut), "Mapa ruszyła bez potrzeby")
    }

    /** Wiersz: sala nad kartą to skok kamery bez ruchu na ekranie, sala pod kartą przesuwa mapę w górę. */
    @Test
    fun jumpsOnlyForSeenRoom() {
        val seen = SeenPlan(camera = VIEW, plan = null)
        val above = seen.tapped(area = null, screen = SCREEN)
        val under = seen.tapped(area = room(topDp = 150.0, bottomDp = 250.0), screen = SCREEN)

        assertEquals(listOf(true, false), listOf(above.isJump, under.isJump), "Ruch kamery po dotknięciu sali")
    }

    /** Wiersz: zasłonięty znak staje podpisem 16 dp nad arkuszem, z zapasem 16 dp od góry i bez ruchu spoza mapy. */
    @Test
    fun liftsSignCoveredBySheetWithMarginAndClamp() {
        val covered = SignReveal(key = "z1", point = pointAt(downDp = 150.0), belowDp = 30.0)
        assertEquals(northLat(-196.0), VIEW.revealing(covered, SCREEN, 360.0).center.latitude, 1e-9, "Zły ruch")
        val high = SignReveal(key = "z2", point = pointAt(downDp = 100.0), aboveDp = 400.0, belowDp = 30.0)
        assertEquals(northLat(-104.0), VIEW.revealing(high, SCREEN.copy(top = 40.dp)).center.latitude, 1e-9, "Zapas")
        val beside = covered.copy(besideOffset = 0.0 to 120.0, besideMinZoom = 18.0)
        val hidden = VIEW.revealing(covered.copy(point = pointAt(-300.0)), SCREEN)
        val out = SignReveal("z3", GeoPoint(17.07, 51.11), belowDp = 30.0)
        assertEquals(listOf(VIEW, VIEW), listOf(hidden, VIEW.revealing(out, SCREEN, 100.0)), "Ruch poza mapą")
        assertEquals(northLat(-316.0), VIEW.revealing(beside, SCREEN).center.latitude, 1e-9, "Brak odsunięcia")
    }

    private companion object {
        val SCREEN = TapScreen(map = 700.dp, top = 0.dp, bottom = 0.dp, card = 300.dp)
        val VIEW = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.11), zoom = 19.0)

        fun northLat(dp: Double): Double = VIEW.shiftedNorth(dp).center.latitude

        fun pointAt(downDp: Double): GeoPoint = GeoPoint(longitude = 17.06, latitude = northLat(-downDp))

        /** Sala od [topDp] do [bottomDp] poniżej środka wolnej części mapy. */
        fun room(topDp: Double, bottomDp: Double): GeoPolygon {
            val north = VIEW.shiftedNorth(-topDp).center.latitude
            val south = VIEW.shiftedNorth(-bottomDp).center.latitude
            val ring =
                listOf(
                    GeoPoint(longitude = 17.059, latitude = north),
                    GeoPoint(longitude = 17.061, latitude = north),
                    GeoPoint(longitude = 17.061, latitude = south),
                    GeoPoint(longitude = 17.059, latitude = south),
                    GeoPoint(longitude = 17.059, latitude = north),
                )
            return GeoPolygon(listOf(ring))
        }
    }
}
