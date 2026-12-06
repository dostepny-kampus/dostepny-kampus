/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.bar.BottomBar
import io.github.dostepnykampus.core.designsystem.bar.BottomBarItem
import io.github.dostepnykampus.core.designsystem.bar.BottomBarItems
import io.github.dostepnykampus.core.designsystem.bar.NavigationIcons
import io.github.dostepnykampus.core.designsystem.card.PrimaryAction
import io.github.dostepnykampus.core.designsystem.card.SymbolCard
import io.github.dostepnykampus.core.designsystem.choice.ChoiceOption
import io.github.dostepnykampus.core.designsystem.map.FloorOption
import io.github.dostepnykampus.core.designsystem.map.FloorOptions
import io.github.dostepnykampus.core.designsystem.map.FloorPicker
import io.github.dostepnykampus.core.designsystem.map.FloorPickerLayout
import io.github.dostepnykampus.core.designsystem.marking.BarrierTypeField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Wskaźnik fokusu klawiatury: w trybie klawiatury przycisk, karta wyboru i piętro po przejściu klawiszem Tab mają
 * ramkę `primary` poza swoją krawędzią, a bez fokusu w tym miejscu jest tło.
 *
 * Wymagania: NFR-15, NFR-16
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class FocusRingTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun drawsRingOnlyWithKeyboardFocus() {
        assertRingOnFocus { PrimaryAction(onClick = {}) { Text("Dalej") } }
    }

    /** Karta wyboru jednej opcji (uciążliwość, rola, decyzja, oznaczenie wejścia). Wymagania: NFR-15, NFR-16 */
    @Test
    fun drawsRingOnChoiceCard() {
        assertRingOnFocus { ChoiceOption(isChosen = false, onChoose = {}) { Text("Utrudnia") } }
    }

    /** Piętro w liście wyboru piętra. Wymagania: NFR-15, NFR-16, US7.2 */
    @Test
    fun drawsRingOnFloor() {
        val options = FloorOptions(listOf(FloorOption(key = "0", label = "Parter")))
        assertRingOnFocus {
            FloorPicker(options = options, selectedKey = null, onSelect = {}, layout = FloorPickerLayout.LIST)
        }
    }

    /** Pozycja paska dolnego. Wymagania: NFR-15, NFR-16 */
    @Test
    fun drawsRingOnBottomBarItem() {
        val map = BottomBarItem(label = "Mapa", icon = NavigationIcons.Map)
        val items = BottomBarItems(listOf(map, BottomBarItem(label = "Pomoc", icon = NavigationIcons.Help)))
        assertRingOnFocus(isAnchored = true) {
            BottomBar(items = items, selectedIndex = 1, onSelect = {})
        }
    }

    /** Wiersz budynku w arkuszu wyboru. Wymagania: NFR-15, NFR-16 */
    @Test
    fun drawsRingOnSymbolCard() {
        assertRingOnFocus(isAnchored = true) {
            SymbolCard(symbol = "C-13", description = "Budynek C-13", action = null, onClick = {}) { Text("C-13") }
        }
    }

    /** Pole typu bariery. Wymagania: NFR-15, NFR-16 */
    @Test
    fun drawsRingOnBarrierTypeField() {
        assertRingOnFocus(isAnchored = true) {
            BarrierTypeField(type = null, onPick = {})
        }
    }

    private fun assertRingOnFocus(isAnchored: Boolean = false, content: @Composable () -> Unit) {
        var primary = Color.Unspecified
        var inputMode: InputModeManager? = null
        compose.setContent {
            DostepnyKampusTheme {
                primary = MaterialTheme.colorScheme.primary
                inputMode = LocalInputModeManager.current
                Box(modifier = Modifier.testTag(FRAME).background(BACKGROUND).padding(PADDING.dp)) { content() }
            }
        }
        if (!isAnchored) assertEquals("bez fokusu: tło nad elementem", BACKGROUND.toArgb(), ringPixel(null))
        compose.runOnIdle { inputMode?.requestInputMode(InputMode.Keyboard) }
        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.waitForIdle()
        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.waitForIdle()
        val anchor = if (isAnchored) focusedBounds() else null
        assertEquals("z fokusem: ramka nad elementem", primary.toArgb(), ringPixel(anchor))
        assertNotEquals("ramka nie sięga dalej", primary.toArgb(), pixelAbove(anchor, RING_OUTER + 2))
    }

    private fun focusedBounds(): Rect =
        compose
            .onAllNodes(isFocused() or hasClickAction(), useUnmergedTree = true)
            .onFirst()
            .fetchSemanticsNode()
            .boundsInRoot

    private fun ringPixel(anchor: Rect?): Int = pixelAbove(anchor, RING_MIDDLE)

    private fun pixelAbove(anchor: Rect?, offset: Int): Int {
        val image = compose.onNodeWithTag(FRAME).captureToImage().asAndroidBitmap()
        val x = if (anchor == null) image.width / 2 else anchor.center.x.toInt()
        val top = if (anchor == null) PADDING else anchor.top.toInt()
        return image.getPixel(x, top - offset)
    }

    private companion object {
        const val FRAME = "ramka"
        const val PADDING = 24
        const val RING_MIDDLE = 3
        const val RING_OUTER = 5
        val BACKGROUND = Color.White
    }
}
