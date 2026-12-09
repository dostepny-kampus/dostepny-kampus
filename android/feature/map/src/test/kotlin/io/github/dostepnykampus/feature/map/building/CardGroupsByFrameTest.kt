/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.Surface
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Grupy karty V2 z boku składane po kolei, od pierwszej klatki. Wymagania: N9, NFR-19, NFR-51, NFR-56, US2.8 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w914dp-h411dp")
class CardGroupsByFrameTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val scroll = ScrollState(initial = 0)
    private lateinit var scope: CoroutineScope

    /**
     * Wiersz: karta z boku, pierwsza klatka → jest grupa „Wejścia”, „Bariery w budynku” jeszcze nie; po kolejnych
     *   klatkach są wszystkie grupy w tej samej kolejności.
     *
     * Wymagania: NFR-56, N9
     */
    @Test
    fun composesFirstGroupFirst() {
        compose.mainClock.autoAdvance = false
        show()

        compose.onNodeWithText("Wejścia").assertExists()
        compose.onNodeWithText("Bariery w budynku").assertDoesNotExist()

        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Bariery w budynku").assertExists()
    }

    /**
     * Wiersz: przewinięcie do końca treści po złożeniu grup → widać ostatnią grupę, a pozycja przewinięcia jest taka,
     *   jaką ustawiono.
     *
     * Wymagania: US2.8, NFR-51
     */
    @Test
    @Config(qualifiers = "w914dp-h300dp")
    fun scrollsToLaterGroups() {
        show()

        compose.runOnIdle { scope.launch { scroll.scrollTo(scroll.maxValue) } }
        compose.waitForIdle()

        compose.onNodeWithText("Bariery w budynku").assertExists()
        assertEquals("przewinięcie zostaje na końcu treści", scroll.maxValue, scroll.value)
    }

    private fun show() {
        compose.setContent {
            scope = rememberCoroutineScope()
            DostepnyKampusTheme {
                Surface {
                    BuildingCardContent(
                        symbol = "A-1",
                        mode = CardMode.Direct,
                        card =
                            BuildingCardUiState.Ready(
                                symbol = "A-1",
                                name = "Gmach Główny",
                                entrances = orderedEntrances(listOf(ENTRANCE)),
                                barriers = emptyList(),
                            ),
                        isOnline = true,
                        onShowOnMap = {},
                        onBack = {},
                        onClose = {},
                        onReport = {},
                        onRetry = {},
                        scroll = scroll,
                    )
                }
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
