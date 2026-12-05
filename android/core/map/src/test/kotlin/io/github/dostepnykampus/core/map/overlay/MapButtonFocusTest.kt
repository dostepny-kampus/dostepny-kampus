/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.map.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Ramka fokusu na kontrolce mapy: przycisk i podpis OpenStreetMap. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MapButtonFocusTest {
    @get:Rule
    val compose = createComposeRule()

    /** Ramka pojawia się nad przyciskiem mapy tylko przy fokusie z klawiatury. Wymagania: NFR-15, NFR-16 */
    @Test
    fun drawsRingOnMapButton() {
        assertRingAboveFirstAction {
            MapButton(name = R.string.mapa_powieksz, icon = MapControlIcons.Plus, onClick = {})
        }
    }

    private fun assertRingAboveFirstAction(content: @Composable () -> Unit) {
        var primary = Color.Unspecified
        var inputMode: InputModeManager? = null
        compose.setContent {
            DostepnyKampusTheme {
                primary = MaterialTheme.colorScheme.primary
                inputMode = LocalInputModeManager.current
                Box(Modifier.testTag(FRAME).background(Color.White).padding(PADDING.dp)) {
                    content()
                }
            }
        }
        val bounds = compose.onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot
        val top = bounds.top.toInt()
        assertNotEquals("bez fokusu: bez ramki", primary.toArgb(), pixelAbove(bounds.center.x.toInt(), top))
        compose.runOnIdle { inputMode?.requestInputMode(InputMode.Keyboard) }
        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.waitForIdle()
        assertEquals("z fokusem: ramka nad odsyłaczem", primary.toArgb(), pixelAbove(bounds.center.x.toInt(), top))
    }

    private fun pixelAbove(x: Int, top: Int): Int {
        val image = compose.onNodeWithTag(FRAME).captureToImage().asAndroidBitmap()
        return image.getPixel(x, top - RING_MIDDLE)
    }

    private companion object {
        const val FRAME = "ramka"
        const val PADDING = 24
        const val RING_MIDDLE = 3
    }
}
