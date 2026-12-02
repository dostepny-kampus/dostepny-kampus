/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.room

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapInset
import io.github.dostepnykampus.feature.map.camera.choice.ShownCamera
import io.github.dostepnykampus.feature.map.room.RoomCardFixtures.FOUND
import io.github.dostepnykampus.feature.map.room.RoomCardFixtures.VIA_LIFT
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Model kamery karty sali: czynność, pomiar karty, dotknięcie sali i znaku planu. Wymagania: US18.1, US16.1, NFR-56 */
class RoomCameraModelTest {
    private val before = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.11), zoom = 18.0)
    private val after = before.copy(zoom = 19.0)
    private val inset = MapInset(top = 120.0)
    private val open = OpenRoom(card = RoomCard(found = FOUND, way = VIA_LIFT), onClose = {}, onStep = {})
    private val scene = RoomScene(room = open, isOnMap = true, plan = null)

    /** Wiersz: karta sali, otwarcie sali widzi widok i dopełnienie sprzed czynności. Wymagania: US18.1, NFR-56 */
    @Test
    fun roomOpenSeesViewBefore() {
        val shown = ShownCamera()
        val model = RoomCameraModel(shown)
        shown.keep(shown = before, inset = inset)
        model.begin(next = 1L to null, plan = "A-1")
        shown.keep(shown = after, inset = MapInset())
        assertEquals(SeenPlan(camera = before, plan = "A-1"), model.seen, "widok sprzed czynności")
        assertEquals(inset, model.seenInset, "dopełnienie sprzed czynności")
    }

    /** Wiersz: karta sali, wybór kroku jako nowa czynność widzi widok po poprzedniej. Wymagania: US18.2, NFR-56 */
    @Test
    fun stepSeesViewAfterOpen() {
        val shown = ShownCamera()
        val model = RoomCameraModel(shown)
        model.begin(next = 1L to null, plan = "A-1")
        shown.rest(after)
        model.begin(next = 2L to null, plan = "A-1")
        assertEquals(SeenPlan(camera = after, plan = "A-1"), model.seen, "widok po poprzedniej czynności")
    }

    /** Wysokość karty zostaje z pierwszego niezerowego pomiaru w czynności. Wymagania: US18.1, NFR-56 */
    @Test
    fun keepsFirstCardHeight() {
        val model = RoomCameraModel(ShownCamera())
        model.begin(next = 1L to null, plan = null)
        model.measure(cover = 0)
        model.measure(cover = 300)
        model.measure(cover = 500)
        assertEquals(300, model.held, "pierwszy pomiar karty")
        model.begin(next = 2L to null, plan = null)
        assertEquals(0, model.held, "nowa czynność mierzy od nowa")
    }

    /** Wiersz: plan piętra, dotknięta sala zostaje dotknięta do zamknięcia karty. Wymagania: US16.1, US18.1 */
    @Test
    fun tappedRoomUntilClose() {
        val model = RoomCameraModel(ShownCamera())
        model.tap(FOUND.room.id)
        model.follow(isOpenNow = true)
        assertTrue(model.isTouched(scene), "dotknięta sala")
        model.follow(isOpenNow = false)
        model.follow(isOpenNow = true)
        assertFalse(model.isTouched(scene), "zamknięcie karty kasuje dotknięcie")
    }

    /** Wiersz: plan piętra, arkusz znaku planu to zawsze dotknięcie na planie. Wymagania: US16.1, NFR-56 */
    @Test
    fun planSignIsTouched() {
        val model = RoomCameraModel(ShownCamera())
        assertTrue(model.isTouched(RoomScene(room = null, isOnMap = false, plan = null, sign = "s-1")), "znak planu")
    }
}
