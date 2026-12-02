/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera.choice

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.camera.CONTROL_MILLIS
import io.github.dostepnykampus.feature.map.camera.CameraMotion
import io.github.dostepnykampus.feature.map.camera.CameraTransition
import io.github.dostepnykampus.feature.map.camera.MapCamera
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Pamięć ruchu wybranego w tabeli zamiarów. Wymagania: US18.1, NFR-56 */
class MoveMemoryTest {
    /** Wybrany ruch wraca, dopóki mapa stoi w jego celu. */
    @Test
    fun repeatsChosenAtItsView() {
        val memory = MoveMemory()
        memory.chose(MOVE)
        memory.shown(VIEW)

        assertEquals(MOVE, memory.repeat(target = VIEW, at = VIEW), "Wybrany ruch nie wrócił")
    }

    /** Inny widok na mapie albo gest osoby kasuje wybrany ruch. */
    @Test
    fun forgetsAfterOtherViewOrGesture() {
        val other = MoveMemory()
        other.chose(MOVE)
        other.shown(VIEW.copy(zoom = 17.0))
        val gesture = MoveMemory()
        gesture.chose(MOVE)
        gesture.forget()

        assertNull(other.repeat(target = VIEW, at = VIEW), "Ruch został po innym widoku")
        assertNull(gesture.repeat(target = VIEW, at = VIEW), "Ruch został po geście")
    }

    private companion object {
        val VIEW = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.107), zoom = 18.0)
        val MOVE = CameraTransition(camera = VIEW, motion = CameraMotion.EASE, durationMillis = CONTROL_MILLIS)
    }
}
