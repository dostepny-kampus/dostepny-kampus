/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * R1: przycisk „Pokaż mapę” / „Pokaż listę” w nagłówku „Do sprawdzenia”, opis mapy i nazwy znaków dla TalkBack.
 *
 * Wymagania: US10.4, NFR-18, NFR-19
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp")
class ReviewQueueMapTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** R1 otwiera się na liście, a wybór widoku nie jest zapamiętywany. */
    @Test
    fun opensOnList() {
        show(ReviewQueueUiState.Ready(waiting = listOf(queued("a", 27)), mine = emptyList()))
        compose.onNodeWithText("Pokaż mapę").assertIsDisplayed()
        compose.onNodeWithText("Weź do sprawdzenia").assertIsDisplayed()
    }

    /** „Pokaż mapę” podmienia karty „Do sprawdzenia” na mapę, a „Pokaż listę” wraca do kart. */
    @Test
    fun switchesBetweenMapAndList() {
        show(ReviewQueueUiState.Ready(waiting = listOf(queued("a", 27)), mine = listOf(queued("m", 20))))
        compose.onNodeWithText("Pokaż mapę").performClick()
        compose.onNodeWithText("Pokaż listę").assertIsDisplayed()
        compose.onNodeWithText("Weź do sprawdzenia").assertDoesNotExist()
        compose.onNodeWithText("Otwórz").assertIsDisplayed()
        compose.onNodeWithText("Pokaż listę").performClick()
        compose.onNodeWithText("Weź do sprawdzenia").assertIsDisplayed()
    }

    /** Przycisku nie ma w pustej kolejce. */
    @Test
    fun hidesSwitchWhenEmpty() {
        show(ReviewQueueUiState.Ready(waiting = emptyList(), mine = listOf(queued("m", 20))))
        compose.onNodeWithText("Pokaż mapę").assertDoesNotExist()
    }

    /** TalkBack czyta mapę z liczbą zgłoszeń i nazwę każdego znaku z typem i budynkiem. Wymagania: NFR-18 */
    @Test
    fun describesMapAndSigns() {
        show(ReviewQueueUiState.Ready(waiting = listOf(queued("a", 27), queued("b", 26)), mine = emptyList()))
        compose.onNodeWithText("Pokaż mapę").performClick()
        compose.onNodeWithContentDescription(MAP_NAME).assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Zgłoszenie do sprawdzenia: Próg, budynek C-13").assertCountEquals(2)
    }

    /** Mapa w niskim oknie ma najwyżej 60% wysokości okna. Wymagania: NFR-22, NFR-53 */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun limitsMapHeightInShortWindow() {
        showMap()
        compose.onNodeWithContentDescription(MAP_NAME).assertHeightIsEqualTo(216.dp)
    }

    /** Mapa w oknie pionowym ma 340 dp. Wymagania: NFR-53 */
    @Test
    fun keepsMapHeightInPortraitWindow() {
        showMap()
        compose.onNodeWithContentDescription(MAP_NAME).assertHeightIsEqualTo(340.dp)
    }

    private fun showMap() {
        show(ReviewQueueUiState.Ready(waiting = listOf(queued("a", 27), queued("b", 26)), mine = emptyList()))
        compose.onNodeWithText("Pokaż mapę").performClick()
    }

    private fun show(state: ReviewQueueUiState) {
        compose.setContent {
            DostepnyKampusTheme {
                ReviewQueueContent(state = state, onBack = {}, onOpen = {}, onClaim = {}, onRetry = {})
            }
        }
    }

    private companion object {
        const val MAP_NAME = "Mapa kampusu z 2 zgłoszeniami do sprawdzenia. Te same zgłoszenia są w widoku Lista."
    }
}
