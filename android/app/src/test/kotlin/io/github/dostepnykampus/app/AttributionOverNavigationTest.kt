/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.view.ViewGroup
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ATTRIBUTION = "© OpenStreetMap"

private const val GESTURE_BAR = 48

private const val BUTTON_BAR = 96

/**
 * Podpis „© OpenStreetMap” w poziomie: przy nawigacji gestami stoi tak samo nisko jak bez paska systemu, bo pod nim
 * jest tylko uchwyt gestu; przyciski nawigacji systemu na dole podnoszą go nad siebie.
 *
 * Wymagania: N4, N9, NFR-37
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w914dp-h411dp-xhdpi")
class AttributionOverNavigationTest : CampusMapScreenFixture() {
    /** Wiersz: poziom, nawigacja gestami → podpis OSM w tej samej odległości od dołu co bez paska systemu. */
    @Test
    fun keepsAttributionLowOverGestureBar() {
        compose.setContent { Screen() }
        compose.waitForIdle()
        val plain = attributionGap()

        bottomBar(navigation = GESTURE_BAR, tappable = 0)

        assertEquals("podpis nad uchwytem gestu", plain.value, attributionGap().value, 0.5f)
    }

    /** Wiersz: poziom, przyciski nawigacji systemu na dole → podpis OSM nad nimi. */
    @Test
    fun liftsAttributionOverButtonBar() {
        compose.setContent { Screen() }
        compose.waitForIdle()
        val plain = attributionGap()

        bottomBar(navigation = BUTTON_BAR, tappable = BUTTON_BAR)

        val bar = with(compose.density) { BUTTON_BAR.toDp() }
        assertEquals("podpis nad przyciskami systemu", (plain + bar).value, attributionGap().value, 0.5f)
    }

    private fun attributionGap(): Dp =
        compose.onRoot().getBoundsInRoot().bottom - compose.onNodeWithText(ATTRIBUTION).getBoundsInRoot().bottom

    private fun bottomBar(navigation: Int, tappable: Int) {
        val gestures = WindowInsetsCompat.Type.systemGestures() or WindowInsetsCompat.Type.mandatorySystemGestures()
        val insets =
            WindowInsetsCompat
                .Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigation))
                .setInsets(gestures, Insets.of(0, 0, 0, navigation))
                .setInsets(WindowInsetsCompat.Type.tappableElement(), Insets.of(0, 0, 0, tappable))
                .build()
        compose.runOnUiThread {
            val content = compose.activity.findViewById<ViewGroup>(android.R.id.content)
            ViewCompat.dispatchApplyWindowInsets(content.getChildAt(0), insets)
        }
        compose.waitForIdle()
    }
}
