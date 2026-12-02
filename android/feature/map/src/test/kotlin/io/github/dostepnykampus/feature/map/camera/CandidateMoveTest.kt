/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import io.github.dostepnykampus.core.model.GeoPoint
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
        last.chose(chosen)

        val next = last.reveal(target = VIEW, animationScale = 0f)

        assertEquals(chosen, next, "Wybrany ruch nie wrócił")
    }

    private companion object {
        val VIEW = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.107), zoom = 18.0)
    }
}
