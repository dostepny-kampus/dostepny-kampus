/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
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
import org.robolectric.annotation.GraphicsMode

/** Grupy rozwiniętej karty V2 w kolumnach według szerokości karty. Wymagania: N8, N9, NFR-51 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w914dp-h411dp")
class ExpandedCardColumnsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * Wiersz: karta rozwinięta w oknie 914 × 411 dp → „Wejścia” w pierwszej kolumnie, a „Bariery w budynku”
     *   w drugiej, obok, nie pod „Wejściami”.
     *
     * Wymagania: N9, N8
     */
    @Test
    fun putsGroupsInColumns() {
        show()

        val entrances = compose.onNodeWithText("Wejścia").getBoundsInRoot()
        val barriers = compose.onNodeWithText("Bariery w budynku").getBoundsInRoot()
        assertTrue("„Wejścia” w pierwszej kolumnie: $entrances", entrances.left < 100.dp)
        assertTrue("„Bariery w budynku” w drugiej kolumnie: $barriers", barriers.left >= 328.dp)
        assertTrue("druga kolumna zaczyna się u góry: $barriers, $entrances", barriers.top < entrances.top)
    }

    /**
     * Wiersz: ta sama karta w oknie 360 × 800 dp → jedna kolumna, „Bariery w budynku” pod „Wejściami”.
     *
     * Wymagania: N8
     */
    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun keepsOneColumnInNarrowCard() {
        show()

        val entrances = compose.onNodeWithText("Wejścia").getBoundsInRoot()
        val barriers = compose.onNodeWithText("Bariery w budynku").getBoundsInRoot()
        assertTrue("jedna kolumna: $barriers, $entrances", barriers.top >= entrances.bottom)
        assertTrue("ten sam lewy brzeg: $barriers, $entrances", barriers.left == entrances.left)
    }

    /** Zrzut rozwiniętej karty w oknie 914 × 411 dp z grupami w dwóch kolumnach. Wymagania: N9, NFR-22 */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun matchesColumnsMockup() {
        show()

        compose.onRoot().captureRoboImage()
    }

    /** Zrzut tej samej karty w motywie ciemnym. Wymagania: N9, NFR-22 */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "+night")
    fun matchesColumnsDarkMockup() {
        show()

        compose.onRoot().captureRoboImage()
    }

    private fun show() {
        compose.setContent {
            DostepnyKampusTheme {
                Surface { CardOnSurface() }
            }
        }
        compose.waitForIdle()
    }

    @Composable
    private fun CardOnSurface() {
        BuildingCardContent(
            symbol = "A-1",
            mode = CardMode.Expanded,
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
        )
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
