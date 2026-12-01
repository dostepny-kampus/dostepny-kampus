/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val ShortColumn = 170.dp

/** Wspólny wybór piętra: rola wyboru jednej opcji, stan „wybrane” i cel dotyku. Wymagania: NFR-17, NFR-18, NFR-20 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class FloorPickerTest {
    @get:Rule
    val compose = createComposeRule()

    private val options =
        FloorOptions(listOf(FloorOption(key = "p0", label = "Parter"), FloorOption(key = "p1", label = "1 piętro")))
    private val chosen = mutableListOf<FloorOption>()

    private fun show(layout: FloorPickerLayout) {
        compose.setContent {
            DostepnyKampusTheme {
                FloorPicker(options = options, selectedKey = "p1", onSelect = { chosen += it }, layout = layout)
            }
        }
    }

    /** Chipy: każda opcja to przycisk opcji, wybrana ma stan „wybrane”, cel co najmniej 48 dp. Wymagania: NFR-18 */
    @Test
    fun selectsChipAsRadio() {
        show(FloorPickerLayout.CHIPS)
        val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        compose.onNodeWithText("1 piętro").assert(radio).assertIsSelected()
        val parter = compose.onNodeWithText("Parter")
        parter.assert(radio)
        parter.assertIsNotSelected()
        parter.performClick()
        assertEquals("Kliknięcie „Parter” wybiera pierwszą opcję", listOf(options.items.first()), chosen)
        val bounds = compose.onNodeWithText("Parter").getUnclippedBoundsInRoot()
        assertTrue("Chip ma mieć co najmniej 48 dp wysokości", bounds.bottom - bounds.top >= 48.dp)
    }

    /** Lista: opcje na całą szerokość, każda co najmniej 56 dp. Wymagania: NFR-17 */
    @Test
    fun fillsListWidth() {
        show(FloorPickerLayout.LIST)
        val bounds = compose.onNodeWithText("Parter").getUnclippedBoundsInRoot()
        assertEquals("Opcja ma zajmować całą szerokość", 360.dp, bounds.right - bounds.left)
        assertTrue("Opcja ma mieć co najmniej 56 dp wysokości", bounds.bottom - bounds.top >= 56.dp)
    }

    /**
     * Kolumna: w kółku krótki napis, TalkBack czyta pełną etykietę jako przycisk opcji, wybrana ma stan
     * „wybrane”, cel co najmniej 48 dp. Wymagania: NFR-17, NFR-18, US16.1
     */
    @Test
    fun readsFullLabelInColumn() {
        compose.setContent {
            DostepnyKampusTheme {
                val short = options.items.map { it.copy(short = it.key) }
                FloorPicker(
                    options = FloorOptions(short),
                    selectedKey = "p1",
                    onSelect = { chosen += it },
                    layout = FloorPickerLayout.COLUMN,
                )
            }
        }
        val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        compose.onNodeWithContentDescription("1 piętro").assert(radio).assertIsSelected()
        val parter = compose.onNodeWithContentDescription("Parter")
        parter.assertIsNotSelected()
        parter.performClick()
        assertEquals("Kliknięcie „Parter” wybiera piętro w kolumnie", listOf("p0"), chosen.map { it.key })
        val bounds = parter.getUnclippedBoundsInRoot()
        assertTrue("Piętro w kolumnie ma mieć co najmniej 48 dp", bounds.bottom - bounds.top >= 48.dp)
        compose.onNodeWithText("Piętro").assertExists()
    }

    /**
     * Kolumna niższa niż jej piętra: wybrane najniższe piętro jest w całości widoczne, strzałka u góry mówi, że wyżej
     * są piętra, a strzałki u dołu nie ma. Wymagania: US16.1, NFR-20
     */
    @Test
    fun marksHiddenFloorsInShortColumn() {
        val floors = (3 downTo -1).map { FloorOption(key = "p$it", label = "Piętro $it", short = "$it") }
        compose.setContent {
            DostepnyKampusTheme {
                Box(Modifier.height(ShortColumn)) {
                    FloorPicker(
                        options = FloorOptions(floors),
                        selectedKey = "p-1",
                        onSelect = {},
                        layout = FloorPickerLayout.COLUMN,
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Piętro -1").assertIsDisplayed()
        compose.onNodeWithTag(FLOORS_ABOVE_TAG).assertExists()
        compose.onNodeWithTag(FLOORS_BELOW_TAG).assertDoesNotExist()
    }

    /** Kolumna o najmniejszej wysokości własnej: wybrane środkowe piętro widać w całości między szewronami. */
    @Test
    fun keepsFloorInMinimalColumn() {
        checkFloorBetweenArrows()
    }

    /** To samo przy czcionce 200 %: wybrane piętro widać w całości między szewronami. */
    @Test
    @Config(fontScale = 2f)
    fun keepsFloorInMinimalColumnAt200() {
        checkFloorBetweenArrows()
    }

    private fun checkFloorBetweenArrows() {
        val floors = (3 downTo -1).map { FloorOption(key = "p$it", label = "Piętro $it", short = "$it") }
        compose.setContent {
            DostepnyKampusTheme {
                Box(Modifier.height(IntrinsicSize.Min)) {
                    FloorPicker(
                        options = FloorOptions(floors),
                        selectedKey = "p1",
                        onSelect = {},
                        layout = FloorPickerLayout.COLUMN,
                    )
                }
            }
        }
        compose.waitForIdle()

        val selected = compose.onNodeWithContentDescription("Piętro 1").getBoundsInRoot()
        val whole = compose.onNodeWithContentDescription("Piętro 1").getUnclippedBoundsInRoot()
        val above = compose.onNodeWithTag(FLOORS_ABOVE_TAG).getUnclippedBoundsInRoot()
        val below = compose.onNodeWithTag(FLOORS_BELOW_TAG).getUnclippedBoundsInRoot()
        assertEquals("wybrane piętro nie jest przycięte", whole, selected)
        assertTrue("wybrane piętro pod szewronem u góry: $whole, $above", whole.top >= above.bottom)
        assertTrue("wybrane piętro nad szewronem u dołu: $whole, $below", whole.bottom <= below.top)
    }

    /** Czcionka 200 %: napisy rosną, a cel dotyku zostaje co najmniej 48 dp. Wymagania: NFR-20 */
    @Test
    @Config(fontScale = 2f)
    fun fitsChipsInLargeFont() {
        show(FloorPickerLayout.CHIPS)
        val bounds = compose.onNodeWithText("1 piętro").getUnclippedBoundsInRoot()
        assertTrue("Chip przy czcionce 200 % ma mieć co najmniej 48 dp", bounds.bottom - bounds.top >= 48.dp)
    }

    /** W niskim oknie 6 pięter układa się w dwóch kolumnach jak w windzie i zachowuje kolejność TalkBack. */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun usesTwoColumnsInShortWindow() {
        val floors = (4 downTo -1).map { FloorOption(key = "p$it", label = "Piętro $it", short = "$it") }
        compose.setContent {
            DostepnyKampusTheme {
                Box(Modifier.height(220.dp)) {
                    FloorPicker(
                        options = FloorOptions(floors),
                        selectedKey = "p0",
                        onSelect = {},
                        layout = FloorPickerLayout.COLUMN,
                    )
                }
            }
        }
        compose.waitForIdle()
        val f3 = compose.onNodeWithContentDescription("Piętro 3").getUnclippedBoundsInRoot()
        val f4 = compose.onNodeWithContentDescription("Piętro 4").getUnclippedBoundsInRoot()
        val f1 = compose.onNodeWithContentDescription("Piętro 1").getUnclippedBoundsInRoot()
        val f2 = compose.onNodeWithContentDescription("Piętro 2").getUnclippedBoundsInRoot()
        assertEquals("Piętra 3 i 4 stoją w jednym rzędzie", f3.top, f4.top)
        assertTrue("Piętro 3 stoi po lewej od piętra 4: $f3, $f4", f3.right <= f4.left)
        assertEquals("Piętra 1 i 2 stoją w jednym rzędzie", f1.top, f2.top)
        assertTrue("Rząd 3-4 stoi nad rzędem 1-2: $f3, $f1", f3.bottom <= f1.top)
        val indices =
            floors.map { floor ->
                compose
                    .onNodeWithContentDescription(floor.label)
                    .fetchSemanticsNode()
                    .config[SemanticsProperties.TraversalIndex]
            }
        assertEquals("Kolejność TalkBack rośnie od najwyższego piętra", indices.sorted(), indices)
    }

    /** W wysokim oknie 6 pięter zostaje w jednej kolumnie mimo ograniczonej wysokości. */
    @Test
    fun keepsOneColumnInTallWindow() {
        val floors = (4 downTo -1).map { FloorOption(key = "p$it", label = "Piętro $it", short = "$it") }
        compose.setContent {
            DostepnyKampusTheme {
                Box(Modifier.height(220.dp)) {
                    FloorPicker(
                        options = FloorOptions(floors),
                        selectedKey = "p4",
                        onSelect = {},
                        layout = FloorPickerLayout.COLUMN,
                    )
                }
            }
        }
        compose.waitForIdle()
        val f4 = compose.onNodeWithContentDescription("Piętro 4").getUnclippedBoundsInRoot()
        val f3 = compose.onNodeWithContentDescription("Piętro 3").getUnclippedBoundsInRoot()
        assertEquals("W wysokim oknie piętra stoją w jednej kolumnie", f4.left, f3.left)
        assertTrue("Piętro 4 stoi nad piętrem 3: $f4, $f3", f4.bottom <= f3.top)
    }

    /** Szewrony przewijania są przyciskami 48 dp i przewijają kolumnę o kolejny rząd. */
    @Test
    fun scrollsRowOnChevronClick() {
        val floors = (4 downTo -1).map { FloorOption(key = "p$it", label = "Piętro $it", short = "$it") }
        compose.setContent {
            DostepnyKampusTheme {
                Box(Modifier.height(ShortColumn)) {
                    FloorPicker(
                        options = FloorOptions(floors),
                        selectedKey = "p4",
                        onSelect = {},
                        layout = FloorPickerLayout.COLUMN,
                    )
                }
            }
        }
        compose.waitForIdle()
        val down = compose.onNodeWithContentDescription("Niższe piętra")
        val downBounds = down.getUnclippedBoundsInRoot()
        assertTrue("Szewron ma co najmniej 48 dp wysokości", downBounds.bottom - downBounds.top >= 48.dp)
        val before = compose.onNodeWithContentDescription("Piętro 4").getUnclippedBoundsInRoot().top
        down.performClick()
        compose.waitForIdle()
        val after = compose.onNodeWithContentDescription("Piętro 4").getUnclippedBoundsInRoot().top
        assertTrue("Dotknięcie „Niższe piętra” przesuwa listę w górę: przed=$before, po=$after", after < before)
        compose.onNodeWithContentDescription("Wyższe piętra").assertExists()
    }
}
