/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera.choice

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.camera.CameraMotion
import io.github.dostepnykampus.feature.map.camera.FreeMap
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapInset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Kandydaci ruchu kamery liczą się bez śladu; pamięć ruchu zmienia tylko wybór. Wymagania: US18.1, NFR-56 */
class CandidateMoveTest {
    /** Odsłonięcie policzone, ale niewybrane, nie wraca jako zapamiętany ruch przy innej skali animacji. */
    @Test
    fun unchosenRevealLeavesNoTrace() {
        val last = ShownCamera()
        last.keep(shown = VIEW, inset = MapInset())
        last.reveal(target = VIEW, animationScale = 1f)

        val next = last.reveal(target = VIEW, animationScale = 0f)

        assertEquals(CameraMotion.NONE, next?.motion, "Niewybrany kandydat wrócił z pamięci")
    }

    /** Wybrane odsłonięcie wraca jako ten sam ruch, dopóki mapa stoi w jego widoku. */
    @Test
    fun chosenRevealIsKept() {
        val last = ShownCamera()
        last.keep(shown = VIEW, inset = MapInset())
        val chosen = checkNotNull(last.reveal(target = VIEW, animationScale = 1f))
        last.memory.chose(chosen)

        val next = last.reveal(target = VIEW, animationScale = 0f)

        assertEquals(chosen, next, "Wybrany ruch nie wrócił")
    }

    /** Mapa po dotknięciu na planie stoi: ruch do widoku bez ruchu na ekranie. Wymagania: US18.1, US16.1 */
    @Test
    fun touchOnPlanStays() {
        val last = ShownCamera()
        last.keep(shown = VIEW, inset = MapInset())

        val stay = last.stay(target = VIEW.copy(zoom = 19.0), free = FREE)

        assertEquals(CameraMotion.NONE, stay?.motion, "Mapa ruszyła po dotknięciu na planie")
    }

    private companion object {
        val FREE = FreeMap(widthDp = 400.0, heightDp = 600.0, endDp = 0.0, marginDp = 24.0)
        val VIEW = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.107), zoom = 18.0)
    }
}
