/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pełny opis karty V2 w leniwej liście: składa grupy w widoku. Wymagania: N9, NFR-19, NFR-51, NFR-56, US2.8 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w914dp-h300dp")
class LazyCardGroupsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val scroll = LazyStaggeredGridState()

    /**
     * Wiersz: karta z boku w niskim oknie, otwarcie → jest grupa „Wejścia”, a „Bariery w budynku” pod nią nie są
     *   jeszcze złożone.
     *
     * Wymagania: NFR-56, N9
     */
    @Test
    fun composesOnlyFirstPage() {
        show()

        compose.onNodeWithText("Wejścia").assertExists()
        compose.onNodeWithText("Bariery w budynku").assertDoesNotExist()
    }

    /**
     * Wiersz: przewinięcie do ostatniej grupy → widać „Bariery w budynku”, a lista stoi na tej grupie.
     *
     * Wymagania: US2.8, NFR-51
     */
    @Test
    fun scrollsToLaterGroups() {
        show()
        val last = compose.runOnIdle { scroll.layoutInfo.totalItemsCount - 1 }

        compose.onNodeWithTag(CARD_LIST_TAG).performScrollToIndex(last)

        compose.onNodeWithText("Bariery w budynku").assertExists()
        val shown = compose.runOnIdle { scroll.layoutInfo.visibleItemsInfo.map { it.index } }
        assertTrue("ostatnia grupa w widoku", last in shown)
    }

    private fun show() {
        compose.setContent {
            DostepnyKampusTheme {
                Surface {
                    BuildingCardContent(
                        symbol = "A-1",
                        mode = CardMode.Direct,
                        card =
                            BuildingCardUiState.Ready(
                                symbol = "A-1",
                                name = "Gmach Główny",
                                entrances = orderedEntrances(ENTRANCES),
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
        compose.waitForIdle()
    }

    private companion object {
        val ENTRANCES =
            (1..6).map { number ->
                Entrance(
                    id = "a1/$number",
                    buildingSymbol = "A-1",
                    name = "Wejście $number",
                    isMain = number == 1,
                    type = null,
                    location = GeoPoint(longitude = 0.5, latitude = 0.5),
                    marking = EntranceMarking.ACCESSIBLE,
                )
            }
    }
}
