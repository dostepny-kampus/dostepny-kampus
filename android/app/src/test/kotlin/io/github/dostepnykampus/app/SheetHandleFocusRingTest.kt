/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ramka fokusu klawiatury na uchwycie arkusza. Wymagania: NFR-15, NFR-16 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class SheetHandleFocusRingTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var inputMode: InputModeManager? = null

    @Composable
    private fun Shell() {
        AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) { route ->
            inputMode = LocalInputModeManager.current
            if (route is MapRoute) {
                Text(text = "mapa", modifier = Modifier.clickable { openBuilding(symbol = "A-1") })
            } else if (route is BuildingRoute) {
                Text(text = "karta")
            }
        }
    }

    /** Uchwyt niskiej karty z fokusem w trybie klawiatury rysuje ramkę przy swojej górnej krawędzi. */
    @Test
    fun drawsRingOnFocusedHandle() {
        compose.setContent { Shell() }
        compose.onNodeWithText("mapa").performClick()
        compose.waitForIdle()
        compose.runOnIdle { inputMode?.requestInputMode(InputMode.Keyboard) }
        val handle = compose.onNode(sheetHandle(isExpanded = false))
        val bounds = handle.getUnclippedBoundsInRoot()
        val top = bounds.top.value.toInt()
        val before = ringBand(top)
        handle.performSemanticsAction(SemanticsActions.RequestFocus)
        compose.waitForIdle()
        handle.assertIsFocused()
        assertTrue("ramka wewnątrz uchwytu po fokusie klawiatury", before != ringBand(top))
    }

    private fun ringBand(top: Int): List<Int> {
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        val column = image.width / 2
        return (1..RING_BAND).map { image.getPixel(column, top + it) }
    }

    private companion object {
        const val RING_BAND = 8
    }
}
