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

/** Tabela „zamiar → ruch kamery” z jawnym pierwszeństwem. Wymagania: US2.8, US18.1, NFR-56 */
class CameraChoiceTest {
    /** Wiersz: budynek nad kartą wygrywa z każdym innym zamiarem w tej samej klatce. */
    @Test
    fun buildingOverCardWins() {
        val choice = CameraChoice(overCard = OVER_CARD, area = AREA, sign = SIGN, shown = SHOWN).chosen()

        assertEquals(CameraIntent.BUILDING_OVER_CARD to OVER_CARD, choice, "Nad kartą nie wygrał")
    }

    /** Wiersz: wybrany teren wygrywa z odsłonięciem znaku i z pokazanym widokiem. */
    @Test
    fun areaBeatsSignAndShown() {
        val choice = CameraChoice(area = AREA, sign = SIGN, shown = SHOWN).chosen()

        assertEquals(CameraIntent.AREA_CHOSEN to AREA, choice, "Teren nie wygrał")
    }

    /** Wiersz: odsłonięcie znaku wygrywa z pokazanym widokiem. */
    @Test
    fun signBeatsShown() {
        val choice = CameraChoice(sign = SIGN, shown = SHOWN).chosen()

        assertEquals(CameraIntent.SIGN_REVEALED to SIGN, choice, "Znak nie wygrał")
    }

    /** Wiersz: mapa stojąca po dotknięciu na planie wygrywa z pokazanym widokiem. */
    @Test
    fun planTouchBeatsShown() {
        val choice = CameraChoice(kept = KEPT, shown = SHOWN).chosen()

        assertEquals(CameraIntent.PLAN_TOUCH_KEPT to KEPT, choice, "Dotknięcie na planie nie wygrało")
    }

    /** Wiersz: sam pokazany widok (punkt, wejście, sala, zamknięcie arkusza) to ruch, gdy nic innego nie chce. */
    @Test
    fun shownIsLastRow() {
        val choice = CameraChoice(shown = SHOWN).chosen()

        assertEquals(CameraIntent.VIEW_SHOWN to SHOWN, choice, "Pokazany widok nie dał ruchu")
    }

    /** Bez żadnego zamiaru kamera stoi. */
    @Test
    fun noIntentNoMove() {
        assertNull(CameraChoice().chosen(), "Ruch bez zamiaru")
    }

    private companion object {
        val OVER_CARD = move(latitude = 51.1070)
        val AREA = move(latitude = 51.1080)
        val SIGN = move(latitude = 51.1090)
        val SHOWN = move(latitude = 51.1100)
        val KEPT = move(latitude = 51.1110)

        fun move(latitude: Double) =
            CameraTransition(
                camera = MapCamera(center = GeoPoint(longitude = 17.06, latitude = latitude), zoom = 17.0),
                motion = CameraMotion.EASE,
                durationMillis = CONTROL_MILLIS,
            )
    }
}
