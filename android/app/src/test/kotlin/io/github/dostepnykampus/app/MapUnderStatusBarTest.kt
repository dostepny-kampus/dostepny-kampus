/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Mapa pod kartą V2, gdy nagłówek V1 odjechał: sięga pod systemowy pasek stanu bez tła, a przyciski mapy stoją pod
 * paskiem stanu. Udawana mapa nie rysuje podkładu, więc pod paskiem widać tło mapy.
 *
 * Wymagania: US2.8, NFR-53
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp")
class MapUnderStatusBarTest : CampusMapScreenFixture() {
    /**
     * Wiersz: karta V2 nad V1, nagłówek odjechał → pod paskiem stanu ta sama barwa co mapa tuż pod nim, bez pasa na
     * całą szerokość. Wymagania: US2.8
     */
    @Test
    fun showsMapUnderStatusBar() {
        showUnderCard()

        val screen = compose.onRoot().captureToImage().asAndroidBitmap()
        val middle = screen.width / 2
        val under = screen.getPixel(middle, STATUS_BAR_HEIGHT / 2)
        val below = screen.getPixel(middle, STATUS_BAR_HEIGHT * 2)
        assertEquals("Barwa pod paskiem stanu inna niż mapy", Integer.toHexString(below), Integer.toHexString(under))
    }

    /**
     * Scenariusz „Przy karcie budynek jest cały widoczny, a mapą sterują przyciski”: mapa pod kartą sięga pod pasek
     * stanu, ale przyciski mapy stoją pod nim. Wymagania: US2.8, NFR-53
     */
    @Test
    fun placesButtonsBelowStatusBar() {
        showUnderCard()

        val up = compose.onNodeWithContentDescription("Przesuń mapę w górę").getBoundsInRoot()
        val bar = with(compose.density) { STATUS_BAR_HEIGHT.toDp() }
        assertTrue("Przycisk na pasku stanu: ${up.top} < $bar", bar > 0.dp && up.top >= bar)
    }

    private fun showUnderCard() {
        compose.setContent { Screen(focus = "C-13", sheet = CARD) }
        compose.runOnUiThread { dispatchStatusBar(compose.activity) }
        compose.waitForIdle()
    }

    private companion object {
        val CARD = 400.dp
    }
}
