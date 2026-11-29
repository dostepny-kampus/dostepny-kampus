/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.building.Floor
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Skrót faktów pod nazwą budynku na karcie V2. Wymagania: US2.3, US2.8 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class FactsShortcutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * Pod nazwą stoją wejście dostępne, winda i toaleta dostosowana, a dalej wejścia, bariery i piętra.
     * Scenariusz: przegladanie-mapy.feature: Karta budynku zaczyna się od skrótu faktów, potem wejścia i bariery
     */
    @Test
    fun showsFactsBeforeGroups() {
        show(facts = facts(elevator = presence(), toilet = presence()))

        val order =
            listOf(
                top(hasText("Gmach Główny")),
                top(hasText("Wejście dostępne")),
                top(chip("Winda")),
                top(chip("Toaleta dostosowana")),
                top(hasText("Wejścia")),
                top(hasText("Bariery w budynku")),
                top(hasText("Piętra")),
            )
        assertTrue("Skrót stoi pod nazwą, przed wejściami, barierami i piętrami: $order", order == order.sorted())
    }

    /** Chip przewija do grupy „Winda i toaleta”. */
    @Test
    fun scrollsToLiftToiletGroup() {
        show(facts = facts(elevator = presence(), toilet = presence()))
        compose.onNode(chip("Winda")).performClick()
        compose.onNodeWithText("Winda i toaleta").assertIsDisplayed()
    }

    /**
     * Fakt bez potwierdzenia w danych nie ma chipu, a bez żadnego faktu skrótu nie ma wcale.
     * Scenariusz: przegladanie-mapy.feature: Skrót nie pokazuje faktu bez potwierdzenia w danych
     */
    @Test
    fun hidesFactsWithoutConfirmation() {
        show(facts = facts(elevator = null, toilet = presence()))
        compose.onNode(chip("Winda")).assertDoesNotExist()
        compose.onNode(chip("Toaleta dostosowana")).assertExists()
    }

    @Test
    fun hidesShortcutWithoutAnyFact() {
        show(facts = facts(elevator = null, toilet = null))
        compose.onNode(chip("Toaleta dostosowana")).assertDoesNotExist()
        compose.onNode(chip("Winda")).assertDoesNotExist()
        compose.onNodeWithText("Wejście dostępne").assertExists()
    }

    private fun chip(label: String) = hasText(label) and hasClickAction()

    private fun top(matcher: SemanticsMatcher): Float {
        val node = compose.onNode(matcher).fetchSemanticsNode()
        return node.positionInRoot.y
    }

    private fun presence() = FloorPresence(floors = listOf(Counted("Parter", 1)), missing = listOf("1 piętro"))

    private fun facts(elevator: FloorPresence?, toilet: FloorPresence?) =
        FloorFacts(
            elevator = elevator,
            toilet = toilet,
            floors =
                listOf(
                    FloorDescription(Floor(id = "P0", label = "Parter", order = 0), listOf(Counted("Aula", 1))),
                    FloorDescription(Floor(id = "P1", label = "1 piętro", order = 1), listOf(Counted("Sala", 8))),
                ),
        )

    private fun show(facts: FloorFacts) {
        compose.setContent {
            DostepnyKampusTheme {
                BuildingCardContent(
                    symbol = "A-1",
                    mode = CardMode.Expanded,
                    card =
                        BuildingCardUiState.Ready(
                            symbol = "A-1",
                            name = "Gmach Główny",
                            entrances = orderedEntrances(listOf(ENTRANCE)),
                            barriers = emptyList(),
                            floors = facts,
                        ),
                    isOnline = true,
                    onShowOnMap = {},
                    onBack = {},
                    onClose = {},
                    onReport = {},
                    onRetry = {},
                )
            }
        }
    }

    private companion object {
        val ENTRANCE =
            Entrance(
                id = "a1-main",
                buildingSymbol = "A-1",
                name = "Główne",
                isMain = true,
                type = null,
                location = GeoPoint(longitude = 0.5, latitude = 0.5),
                marking = EntranceMarking.ACCESSIBLE,
            )
    }
}
