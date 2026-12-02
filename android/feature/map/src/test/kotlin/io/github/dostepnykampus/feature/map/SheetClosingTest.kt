/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapInset
import io.github.dostepnykampus.feature.map.camera.choice.ShownCamera
import io.github.dostepnykampus.feature.map.camera.choice.closingView
import io.github.dostepnykampus.feature.map.camera.reframed
import io.github.dostepnykampus.feature.map.camera.shiftedNorth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Ten sam obraz mapy po zmianie zasłoniętych krawędzi przy zamknięciu arkusza. Wymagania: US18.1, NFR-56 */
class SheetClosingTest {
    /** Wiersz: karta sali z wyszukiwania znika, a pasek wraca: środek idzie na południe o połowę obu. */
    @Test
    fun keepsPictureWhenCardAndBarSwap() {
        val shown = VIEW.reframed(from = MapInset(bottom = 1200.0), to = MapInset(top = 400.0), pxPerDp = 2f)

        assertEquals(VIEW.shiftedNorth(-400.0).center.latitude, shown.center.latitude, 1e-9, "Obraz mapy skoczył")
    }

    /** Wiersz: karta dotkniętej sali nie zmieniała dopełnienia, więc jej zamknięcie zostawia widok. */
    @Test
    fun keepsViewForSameInset() {
        val inset = MapInset(top = 400.0)

        assertEquals(VIEW, VIEW.reframed(from = inset, to = inset, pxPerDp = 2f), "Widok się zmienił")
    }

    /** Wiersz: zamknięcie karty zostawia obraz mapy: ostatni widok pod dopełnieniem bez karty. Wymagania: NFR-56 */
    @Test
    fun keepsPictureOnClose() {
        val last = ShownCamera().apply { keep(shown = VIEW, inset = CARD) }
        val left = last.closingView(wasCovered = true, isCovered = false, hasTarget = false, to = BAR, pxPerDp = 2f)

        assertEquals(VIEW.reframed(from = CARD, to = BAR, pxPerDp = 2f), left, "Obraz mapy się zmienił")
    }

    /** Wiersz: arkusz nadal zasłania mapę albo zaznaczenie samo wyznacza widok, więc bez widoku zamknięcia. */
    @Test
    fun leavesViewWithoutClose() {
        val last = ShownCamera().apply { keep(shown = VIEW, inset = CARD) }
        val covered = last.closingView(wasCovered = true, isCovered = true, hasTarget = false, to = BAR, pxPerDp = 2f)
        val target = last.closingView(wasCovered = true, isCovered = false, hasTarget = true, to = BAR, pxPerDp = 2f)

        assertEquals(null, covered, "Arkusz zasłania mapę")
        assertEquals(null, target, "Zaznaczenie wyznacza widok")
    }

    private companion object {
        val CARD = MapInset(bottom = 1200.0)
        val BAR = MapInset(top = 400.0)

        val VIEW = MapCamera(center = GeoPoint(longitude = 17.06, latitude = 51.11), zoom = 19.0)
    }
}
