/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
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
import io.github.dostepnykampus.core.map.overlay.MapButton
import io.github.dostepnykampus.core.map.overlay.MapControlIcons
import io.github.dostepnykampus.feature.map.building.floor.Counted
import io.github.dostepnykampus.feature.map.building.floor.FactsShortcut
import io.github.dostepnykampus.feature.map.building.floor.FloorFacts
import io.github.dostepnykampus.feature.map.building.floor.FloorPresence
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Ramka fokusu na dotykowych elementach mapy: przycisk mapy, odsyłacz do budynku i chip windy. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MapFocusRingTest {
    @get:Rule
    val compose = createComposeRule()

    /** Ramka pojawia się nad przyciskiem mapy. Wymagania: NFR-15, NFR-16 */
    @Test
    fun drawsRingOnMapButton() {
        assertRingAboveFirstAction {
            MapButton(name = R.string.mapa_powieksz, icon = MapControlIcons.Plus, onClick = {})
        }
    }

    /** Ramka pojawia się nad odsyłaczem tylko przy fokusie z klawiatury. Wymagania: NFR-15, NFR-16 */
    @Test
    fun drawsRingOnBuildingLink() = assertRingAboveFirstAction { BuildingLink(symbol = "C-13", onClick = {}) }

    /** Ramka pojawia się nad chipem windy. Wymagania: NFR-15, NFR-16 */
    @Test
    fun drawsRingOnFactChip() {
        val target = BringIntoViewRequester()
        assertRingAboveFirstAction { FactsShortcut(facts = FACTS, target = target) }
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
        assertFalse("bez fokusu: bez ramki", hasRing(primary, bounds.center.x.toInt(), top))
        compose.runOnIdle { inputMode?.requestInputMode(InputMode.Keyboard) }
        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.waitForIdle()
        assertTrue("z fokusem: ramka nad elementem", hasRing(primary, bounds.center.x.toInt(), top))
    }

    private fun hasRing(ring: Color, x: Int, top: Int): Boolean {
        val image = compose.onNodeWithTag(FRAME).captureToImage().asAndroidBitmap()
        return (top - RING_SEARCH..top + RING_SEARCH).any { image.getPixel(x, it) == ring.toArgb() }
    }

    private companion object {
        val FACTS =
            FloorFacts(
                elevator = FloorPresence(floors = listOf(Counted("Parter", 1)), missing = emptyList()),
                toilet = null,
                floors = emptyList(),
            )
        const val FRAME = "ramka"
        const val PADDING = 24
        const val RING_SEARCH = 12
    }
}
