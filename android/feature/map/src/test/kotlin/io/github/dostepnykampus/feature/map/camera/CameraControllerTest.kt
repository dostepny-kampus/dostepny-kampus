/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import io.github.dostepnykampus.core.map.camera.CameraController
import io.github.dostepnykampus.core.map.camera.CameraEvents
import io.github.dostepnykampus.core.map.camera.CameraMotion
import io.github.dostepnykampus.core.map.camera.CameraMoveState
import io.github.dostepnykampus.core.map.camera.CameraPort
import io.github.dostepnykampus.core.map.camera.CameraTransition
import io.github.dostepnykampus.core.map.camera.CoveredEdges
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.MapInset
import io.github.dostepnykampus.core.map.camera.MapLimits
import io.github.dostepnykampus.core.map.camera.MapMotion
import io.github.dostepnykampus.core.map.camera.edges
import io.github.dostepnykampus.core.map.camera.isSameView
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Sterownik kamery na udawanej mapie i prostokątach testowych (nie dane PWr). */
class CameraControllerTest {
    private val start = view(longitude = 17.0)
    private val near = view(longitude = 17.001)
    private val far = view(longitude = 17.03)
    private val middle = view(longitude = 17.015)
    private val main = limitsOf(west = 16.99)
    private val other = limitsOf(west = 17.02)
    private val bar = MapInset(top = 506.0)
    private val card = MapInset(bottom = 1160.0)
    private val clear = MapInset()
    private val map = FakeCamera(start)
    private val motion = MapMotion()
    private val events = mutableListOf<String>()
    private val controller = CameraController(port = map, motion = motion, events = RecordedEvents())

    /** Pierwszy skok i ruch do tego samego widoku nie czekają na callback ani następny obieg. Wymagania: NFR-56 */
    @Test
    fun staysAfterPlacement() {
        controller.place(far, card)
        assertEquals(shown(far, card), map.camera, "pierwszy widok ustawiony synchronicznie nad kartą")
        assertEquals(CameraMoveState.Idle, controller.state, "skok nie rozpoczyna animacji")
        controller.move(flight(far), card)
        assertEquals(listOf("NONE do ${shown(far, card)}"), map.calls, "tylko skok startowy")
        assertEquals(flight(far).durationMillis, motion.durationMillis, "karta dostaje czas czynności bez ruchu")
        assertFalse(motion.isMoving, "kamera stoi")
        map.runPosted()
        assertEquals(CameraMoveState.Idle, controller.state, "kamera nadal stoi")
        assertEquals(listOf("NONE do ${shown(far, card)}"), map.calls, "bez opóźnionego ruchu")
    }

    /**
     * Wiersz: V1, przelot na inny teren nie jest zatrzymywany przez granice: start zdejmuje granice, granice nowego
     * terenu z czasu przelotu idą do mapy dopiero po jego końcu.
     *
     * Wymagania: US1.8, BR-G5
     */
    @Test
    fun keepsLimitsUntilRest() {
        controller.limit(main)
        controller.move(flight(far), clear)
        controller.limit(other)
        assertEquals(listOf("granice $main", "zdjęte", "FLIGHT do $far"), map.calls, "w przelocie bez granic")
        map.end(reached = true)
        assertEquals("granice $other", map.calls.last(), "po przelocie granice nowego terenu")
        assertEquals(CameraMoveState.Idle, controller.state, "kamera stoi")
    }

    /**
     * Wiersz: V2, nowy budynek w trakcie przelotu: wygrywa nowy cel, koniec starego ruchu niczego nie zmienia.
     *
     * Wymagania: US2.8, NFR-56
     */
    @Test
    fun letsLatestGoalWin() {
        controller.move(flight(far), clear)
        controller.move(ease(near), clear)
        map.endFirst(reached = false)
        assertEquals(2, (controller.state as CameraMoveState.Moving).number, "trwa ruch do nowego celu")
        map.end(reached = true)
        assertEquals(near, map.camera, "kamera w nowym celu")
        assertEquals(CameraMoveState.Idle, controller.state, "kamera stoi")
    }

    /**
     * Wiersz: V1, przelot przerwany bez udziału osoby (skok kamery w MapLibre zgłasza się jak koniec) dochodzi do
     * celu jednym przesunięciem.
     *
     * Wymagania: US1.8, NFR-56
     */
    @Test
    fun resumesCutMove() {
        controller.move(flight(far), clear)
        map.end(reached = false)
        assertEquals("EASE do $far", map.calls.last(), "przesunięcie do celu")
        map.end(reached = true)
        assertEquals(far, map.camera, "kamera w celu")
        assertEquals(CameraMoveState.Idle, controller.state, "kamera stoi")
    }

    /**
     * Wiersz: V1, przelot przerwany bez udziału osoby: karta, pasek i napis widzą ruch aż do spoczynku kamery po
     * wznowieniu, a każdy start z jego czasem.
     *
     * Wymagania: US1.8, NFR-56
     */
    @Test
    fun reportsResumedMotion() {
        controller.move(flight(far), clear)
        assertEquals(1, motion.moves, "start przelotu")
        assertEquals(flight(far).durationMillis, motion.durationMillis, "czas przelotu")
        map.end(reached = false)
        assertTrue(motion.isMoving, "wznowienie to dalszy ruch")
        assertEquals(2, motion.moves, "wznowienie to nowy start")
        map.end(reached = true)
        assertFalse(motion.isMoving, "kamera stoi po wznowionym ruchu")
    }

    /**
     * Wiersz: V1, zmiana terenu: styl dostaje start przelotu i spoczynek kamery od sterownika, także spoczynek
     * z nowymi granicami bez ruchu; port kamery stylu nie zmienia.
     *
     * Wymagania: US1.8, NFR-39
     */
    @Test
    fun tellsStyleAboutFlight() {
        controller.move(flight(far), clear)
        map.end(reached = true)
        controller.limit(other)
        assertEquals(listOf("start FLIGHT", "spoczynek", "spoczynek"), events, "zdarzenia dla stylu")
    }

    /** Wiersz: V1, gest osoby przerywa ruch: kamera stoi od razu, bez wznowienia. Wymagania: NFR-56 */
    @Test
    fun reportsPersonStop() {
        controller.move(flight(far), clear)
        controller.byPerson()
        map.end(reached = false)
        assertFalse(motion.isMoving, "ruch przerwany gestem")
        assertEquals(1, motion.moves, "bez wznowienia")
    }

    /** Wiersz: V1, gest osoby przerywa ruch, a mapa zostaje tam, gdzie osoba ją zatrzymała. Wymagania: NFR-56 */
    @Test
    fun leavesMapToPerson() {
        controller.move(flight(far), clear)
        controller.byPerson()
        map.end(reached = false)
        assertEquals(middle, map.camera, "mapa stoi w miejscu gestu")
        assertEquals(CameraMoveState.Idle, controller.state, "bez ruchu do celu")
    }

    /**
     * Wiersz: V2, karta wjeżdża w trakcie ruchu pod paskiem: ruch idzie dalej do tego samego obrazu mapy, a po nim
     * mapa nie rusza się drugi raz. Wymagania: US2.8, NFR-56
     */
    @Test
    fun keepsPictureWhenCoverChanges() {
        controller.move(ease(near), bar)
        controller.pad(card)
        map.end(reached = true)

        assertEquals(listOf("zdjęte", "EASE do ${shown(near, bar)}", "granice brak"), map.calls, "jeden ruch")
    }

    /** Wiersz: V2, osoba zatrzymała mapę nad kartą: punkt na środku części nad kartą. Wymagania: US2.8 */
    @Test
    fun reportsFocusAboveCard() {
        controller.move(ease(near), card)
        map.end(reached = true)

        assertTrue(controller.focus.isSameView(near), "punkt nad kartą: ${controller.focus}")
    }

    /** Wiersz: V1, kamera już w celu nie rusza. Wymagania: NFR-56 */
    @Test
    fun staysAtGoal() {
        controller.move(ease(near), card)
        map.end(reached = true)
        val calls = map.calls.size

        controller.move(ease(near), card)

        assertEquals(calls, map.calls.size, "bez ruchu")
    }

    /**
     * Wiersz: V1 w poziomie, arkusz z boku zasłania pas 360 dp przy prawej krawędzi. Obraz mapy stoi, a środek
     * części odkrytej leży na zachód o połowę pasa, 180 dp, czyli 180 · 360° / (512 · 2^17) długości.
     *
     * Wymagania: NFR-51, NFR-56
     */
    @Test
    fun keepsPictureUnderSideSheet() {
        val wide = CameraController(port = map, pxPerDp = 2f)
        wide.pad(MapInset(end = 720.0))

        val west = 180.0 * 360.0 / (512.0 * 131_072.0)
        assertTrue(map.calls.isEmpty(), "obraz mapy stoi: ${map.calls}")
        assertEquals(start.center.longitude - west, wide.focus.center.longitude, 1e-12, "środek części odkrytej")
        assertEquals(start.center.latitude, wide.focus.center.latitude, 1e-12, "środek części odkrytej w pionie")
    }

    private fun shown(focus: MapCamera, inset: MapInset) = inset.edges(pxPerDp = 1f).cameraShowing(focus)

    private fun view(longitude: Double) =
        MapCamera(center = GeoPoint(longitude = longitude, latitude = 51.005), zoom = 17.0)

    private fun limitsOf(west: Double) =
        MapLimits(
            bounds = CampusBounds(west = west, south = 51.0, east = west + 0.02, north = 51.01),
            widthDp = 400.0,
            heightDp = 600.0,
        )

    private fun flight(to: MapCamera) =
        CameraTransition(camera = to, motion = CameraMotion.FLIGHT, durationMillis = 1000L)

    private fun ease(to: MapCamera) = CameraTransition(camera = to, motion = CameraMotion.EASE, durationMillis = 400L)

    private inner class RecordedEvents : CameraEvents {
        override fun started(motion: CameraMotion, zoom: Double) {
            events += "start $motion"
        }

        override fun rested(zoom: Double) {
            events += "spoczynek"
        }
    }

    private inner class FakeCamera(override var camera: MapCamera) : CameraPort {
        val calls = mutableListOf<String>()
        val running = mutableListOf<Pair<MapCamera, () -> Unit>>()
        private val posted = mutableListOf<() -> Unit>()

        override fun lift() {
            calls += "zdjęte"
        }

        override fun move(camera: MapCamera, motion: CameraMotion, millis: Long, end: () -> Unit) {
            calls += "$motion do $camera"
            if (motion == CameraMotion.NONE) this.camera = camera
            running += camera to end
        }

        override fun rest(limits: MapLimits?) {
            calls += "granice ${limits ?: "brak"}"
        }

        override fun post(block: () -> Unit) {
            posted += block
        }

        override fun cover(edges: CoveredEdges) = Unit

        fun end(reached: Boolean) {
            endLast(reached)
            runPosted()
        }

        fun endFirst(reached: Boolean) {
            val (target, end) = running.removeAt(0)
            camera = if (reached) target else middle
            end()
            runPosted()
        }

        fun endWithoutPost() = endLast(reached = true)

        fun runPosted() {
            while (posted.isNotEmpty()) posted.removeAt(0)()
        }

        private fun endLast(reached: Boolean) {
            val (target, end) = running.removeAt(running.lastIndex)
            camera = if (reached) target else middle
            end()
        }
    }
}
