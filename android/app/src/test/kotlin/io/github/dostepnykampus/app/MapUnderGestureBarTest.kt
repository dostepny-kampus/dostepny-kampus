/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val GESTURE_BAR_PX = 48
private const val MAP = "mapa"

/** Telefon w poziomie z paskiem gestów systemu: mapa V1 sięga dolnej krawędzi okna, bez pustego pasa pod sobą. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w914dp-h411dp-land-xhdpi", sdk = [36])
class MapUnderGestureBarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Wiersz: okno 914×411 dp z dolnym wcięciem gestów: widok mapy ma dół okna. Wymagania: NFR-22, NFR-51 */
    @Test
    fun drawsMapUnderGestureBar() {
        compose.setContent {
            DostepnyKampusTheme {
                AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) { route ->
                    if (route is MapRoute) Box(Modifier.fillMaxSize().testTag(MAP))
                }
            }
        }
        val bars =
            WindowInsetsCompat
                .Builder()
                .setInsets(Type.mandatorySystemGestures(), Insets.of(0, 0, 0, GESTURE_BAR_PX))
                .build()
        val view = compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        compose.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(view, bars) }
        compose.waitForIdle()

        val map = compose.onNodeWithTag(MAP).getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        assertEquals("Dół mapy", root.bottom, map.bottom)
    }
}
