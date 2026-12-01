/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building.floor

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.building.Floor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * „Sale piętra” w rozwiniętym opisie piętra na karcie V2: numery sal jako przyciski, dwa rzędy przy długiej liście
 * i przycisk, który pokazuje resztę numerów i wraca do dwóch rzędów.
 *
 * Wymagania: US18.1, NFR-17, NFR-18, NFR-19
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class FloorRoomsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Numery stoją pod nagłówkiem w kolejności z faktów, a numer daje piętro i swoją salę. */
    @Test
    fun showsNumbersAsButtons() {
        val shown = mutableListOf<Pair<String, FloorRoom>>()
        show(rooms = SHORT, onShowRoom = { floor, room -> shown += floor to room })
        compose.onNode(hasText(TITLE) and isHeading()).assertExists()
        SHORT.forEach { compose.onNodeWithText(it.number).assert(hasClickAction()).assertIsDisplayed() }
        compose.onNodeWithText("37/2").performClick()
        assertEquals("Numer nie dał piętra i sali", listOf("P0" to SHORT[1]), shown)
    }

    /** Krótka lista ma wszystkie numery bez przycisku „Pokaż wszystkie sale”. */
    @Test
    fun showsShortListWhole() {
        show(rooms = SHORT)
        compose.onNodeWithText(ALL, substring = true).assertIsNotDisplayed()
    }

    /** Długa lista ma dwa rzędy i przycisk z liczbą sal; ostatni numer czeka na rozwinięcie. */
    @Test
    fun cutsLongListToTwoRows() {
        show(rooms = LONG)
        compose.onNodeWithText("$ALL (${LONG.size})").assert(state("zwinięte")).assertIsDisplayed()
        compose.onNodeWithText(LONG.first().number).assertIsDisplayed()
        compose.onNodeWithText(LONG.last().number).assertIsNotDisplayed()
    }

    /** Rozwinięcie pokazuje wszystkie numery z fokusem na pierwszym nowym, „Pokaż mniej sal” wraca do dwóch rzędów. */
    @Test
    fun expandsAndCollapsesLongList() {
        show(rooms = LONG)
        compose.onNodeWithText("$ALL (${LONG.size})").performClick()
        compose.waitForIdle()
        compose.onNodeWithText(LONG.last().number).assertIsDisplayed()
        val firstNew = LONG.first { room -> compose.onNodeWithText(room.number).isFocused() }
        assertEquals("Fokus nie stoi na numerze zaraz za dwoma rzędami", LONG.indexOf(firstNew), shownBefore())
        compose.onNodeWithText(LESS).assert(state("rozwinięte")).performClick()
        compose.onNodeWithText(LONG.last().number).assertIsNotDisplayed()
        compose.onNodeWithText("$ALL (${LONG.size})").assertIsDisplayed()
    }

    /** Przy czcionce 200% napis przycisku łamie się, a strzałka zostaje obok niego w przycisku. */
    @Test
    fun keepsArrowWithLargeFont() {
        show(rooms = LONG, fontScale = 2f)
        val button = compose.onNode(hasText("$ALL (${LONG.size})") and hasClickAction()).getBoundsInRoot()
        val label = compose.onNodeWithText("$ALL (${LONG.size})", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("Napis zajmuje miejsce strzałki", button.right - label.right >= ARROW)
    }

    /** Piętro z samymi numerami sal też się rozwija. */
    @Test
    fun expandsFloorWithOnlyRooms() {
        compose.setContent { Group(floor = floorWith(SHORT)) }
        compose.onNodeWithText(TITLE).assertDoesNotExist()
        compose.onNodeWithText(FLOOR.label).assert(state("zwinięte")).performClick()
        compose.onNodeWithText(TITLE).assertExists()
    }

    private fun show(
        rooms: List<FloorRoom>,
        onShowRoom: (String, FloorRoom) -> Unit = { _, _ -> },
        fontScale: Float = 1f,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                Group(floor = floorWith(rooms), onShowRoom = onShowRoom)
            }
        }
        compose.onNodeWithText(FLOOR.label).performClick()
        compose.waitForIdle()
    }

    private fun SemanticsNodeInteraction.isFocused(): Boolean = runCatching { assertIsFocused() }.isSuccess

    private fun SemanticsNodeInteraction.isShown(): Boolean = runCatching { assertIsDisplayed() }.isSuccess

    private fun shownBefore(): Int {
        compose.onNodeWithText(LESS).performClick()
        val count = LONG.count { room -> compose.onNodeWithText(room.number).isShown() }
        compose.onNodeWithText("$ALL (${LONG.size})").performClick()
        return count
    }

    private fun floorWith(rooms: List<FloorRoom>) =
        FloorDescription(floor = FLOOR, functions = emptyList(), rooms = rooms)

    private fun state(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    @Composable
    private fun Group(floor: FloorDescription, onShowRoom: (String, FloorRoom) -> Unit = { _, _ -> }) {
        DostepnyKampusTheme {
            Column(Modifier.padding(16.dp)) {
                FloorsGroup(
                    facts = FloorFacts(elevator = null, toilet = null, floors = listOf(floor)),
                    isBasic = false,
                    onShowRoom = onShowRoom,
                )
            }
        }
    }

    private companion object {
        const val TITLE = "Sale piętra"
        const val ALL = "Pokaż wszystkie sale"
        const val LESS = "Pokaż mniej sal"
        val ARROW = 24.dp
        val FLOOR = Floor(id = "P0", label = "Parter", order = 0)
        val SHORT =
            listOf("37/1", "37/2", "38", "38a").mapIndexed { index, number ->
                FloorRoom(room = "r$index", number = number)
            }
        val LONG = (1..20).map { FloorRoom(room = "s$it", number = (100 + it).toString()) }
    }
}
