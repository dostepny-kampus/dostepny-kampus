/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.unit.IntSize
import io.github.dostepnykampus.core.map.camera.CameraMotion
import io.github.dostepnykampus.core.map.camera.FreeMap
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.byControl
import io.github.dostepnykampus.core.map.camera.cameraTransition
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Model kamery wyboru budynku: źródło wyboru, oczekiwanie na pomiar i gest po wyborze. Wymagania: US2.8, NFR-56 */
class BuildingPickTest {
    private val from = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.11), zoom = 16.0)
    private val outline = CampusBounds(west = 17.0610, south = 51.1080, east = 17.0620, north = 51.1086)
    private val free = FreeMap(widthDp = 411.0, heightDp = 400.0, endDp = 160.0, marginDp = 24.0)
    private val sight = TapSight(belowDp = 0.0, topDp = 0.0, bottomDp = 680.0)
    private val view = PickView(from = from, outline = outline, free = free, limits = null, scale = 1f)

    /** Wiersz: V1, dotknięcie konturu → ruch według reguły dotknięcia. Wymagania: US2.8, NFR-56 */
    @Test
    fun tapUsesTapRule() {
        val pick = BuildingPick(isUnderCard = false)
        pick.tap("A-1")
        pick.pick(building = "A-1", view = view, keepsZoom = false, sight = sight)
        val expected = tapTransition(from = from, outline = outline, free = free, sight = sight, animationScale = 1f)
        assertEquals(expected, pick.move, "ruch według źródła wyboru")
    }

    /** Wiersz: V1, „Który budynek?” → wybór jak dotknięcie konturu. Wymagania: US2.8, NFR-56 */
    @Test
    fun choiceSheetCountsAsTap() {
        val pick = BuildingPick(isUnderCard = false)
        pick.follow(null)
        pick.tap("A-2")
        pick.pick(building = "A-2", view = view, keepsZoom = false, sight = sight)
        val expected = tapTransition(from = from, outline = outline, free = free, sight = sight, animationScale = 1f)
        assertEquals(expected, pick.move, "ruch według źródła wyboru")
    }

    /** Wiersz: V1, wynik wyszukiwania → ruch według reguły ruchu do budynku. Wymagania: US1.1, US2.8, NFR-56 */
    @Test
    fun searchUsesBuildingRule() {
        val pick = BuildingPick(isUnderCard = false)
        pick.pick(building = "A-1", view = view, keepsZoom = true, sight = sight)
        val expected =
            cameraTransition(from = from, outline = outline, free = free, animationScale = 1f, keepsZoom = true)
        assertEquals(expected, pick.move, "ruch według źródła wyboru")
    }

    /**
     * Wiersz: V1, karta otwarta, mapa w nowym rozmiarze po obrocie → ruch liczony od nowa w nowej wolnej części.
     * Wymagania: N7, NFR-56
     */
    @Test
    fun newWindowMovesAgain() {
        val pick = BuildingPick(isUnderCard = false)
        val upright = view.copy(window = IntSize(width = 1080, height = 2200))
        pick.pick(building = "A-1", view = upright, keepsZoom = false, sight = sight)
        val turned = view.copy(free = free.copy(widthDp = 600.0), window = IntSize(width = 2400, height = 1000))
        pick.pick(building = "A-1", view = turned, keepsZoom = true, sight = sight)
        val expected =
            cameraTransition(from = from, outline = outline, free = turned.free, animationScale = 1f, keepsZoom = true)
        assertEquals(expected, pick.move, "ruch w nowej wolnej części")
    }

    /** Wiersz: V1, wybór z listy budynków → mapa od razu na budynku, bez ruchu na ekranie. Wymagania: US2.8, NFR-19 */
    @Test
    fun listPickStandsStill() {
        val pick = BuildingPick(isUnderCard = true)
        pick.pick(building = "A-5", view = view, keepsZoom = false, sight = sight)
        assertEquals(CameraMotion.NONE, pick.move?.motion, "bez ruchu na ekranie")
    }

    /** Wiersz: V1, wybór z listy budynków nad mapą czekającą pod listą → bez ruchu na ekranie. Wymagania: NFR-19 */
    @Test
    fun hiddenMapPickStandsStill() {
        val pick = BuildingPick(isUnderCard = false)
        pick.hidden(isHidden = true)
        pick.hidden(isHidden = false)
        pick.pick(building = "A-5", view = view, keepsZoom = false, sight = sight)
        assertEquals(CameraMotion.NONE, pick.move?.motion, "bez ruchu na ekranie")
    }

    /** Wiersz: V1, „Pokaż mapę” z listy bez wyboru, potem wyszukanie → ruch jak zwykle. Wymagania: US2.8, NFR-56 */
    @Test
    fun shownMapPickMoves() {
        val pick = BuildingPick(isUnderCard = false)
        pick.hidden(isHidden = true)
        pick.hidden(isHidden = false)
        pick.pick(building = null, view = view, keepsZoom = false, sight = sight)
        pick.hidden(isHidden = false)
        pick.pick(building = "A-1", view = view, keepsZoom = true, sight = sight)
        assertEquals(
            cameraTransition(from = from, outline = outline, free = free, animationScale = 1f, keepsZoom = true),
            pick.move,
            "ruch według reguły wyszukiwania",
        )
    }

    /** Przed pomiarem mapy wybór czeka bez ruchu, a ruch liczy się raz po pomiarze. Wymagania: US2.8, NFR-56 */
    @Test
    fun waitsForMeasuredMap() {
        val pick = BuildingPick(isUnderCard = false)
        val waiting = pick.pick(building = "A-1", view = null, keepsZoom = false, sight = sight)
        assertEquals(PickState.Waiting("A-1"), waiting, "wybór czeka na pomiar")
        assertNull(pick.move, "bez ruchu przed pomiarem")
        pick.pick(building = "A-1", view = view, keepsZoom = false, sight = sight)
        val first = pick.move
        val zoomed = view.copy(from = from.copy(zoom = 18.0))
        pick.pick(building = "A-1", view = zoomed, keepsZoom = false, sight = sight)
        assertEquals(first, pick.move, "ruch liczony raz na wybór")
    }

    /** Wiersz: V2, gest po wyborze → widok osoby zostaje do wyboru innego budynku. Wymagania: US2.8, NFR-53 */
    @Test
    fun gestureKeepsPersonView() {
        val pick = BuildingPick(isUnderCard = false)
        pick.follow("A-1")
        pick.pick(building = "A-1", view = view, keepsZoom = false, sight = sight)
        val person = from.copy(zoom = 17.5)
        pick.keep(person)
        assertEquals(person.byControl(), pick.move, "przelot do widoku osoby")
        pick.follow("A-2")
        pick.pick(building = "A-2", view = view, keepsZoom = true, sight = sight)
        val expected =
            cameraTransition(from = from, outline = outline, free = free, animationScale = 1f, keepsZoom = true)
        assertEquals(expected, pick.move, "inny budynek zaczyna od swojego ruchu")
    }

    /** Widok osoby po geście nad kartą wraca po obrocie ekranu. Wymagania: US2.8, NFR-22 */
    @Test
    fun gestureSurvivesRotation() {
        val pick = BuildingPick(isUnderCard = false)
        pick.follow("A-1")
        pick.keep(from)
        val saver = BuildingPick.saver(isUnderCard = true)
        val saved = requireNotNull(with(saver) { SaverScope { true }.save(pick) })
        val restored = requireNotNull(saver.restore(saved))
        restored.pick(building = "A-1", view = null, keepsZoom = false, sight = sight)
        assertEquals(from.byControl(), restored.move, "widok osoby po obrocie")
    }
}
