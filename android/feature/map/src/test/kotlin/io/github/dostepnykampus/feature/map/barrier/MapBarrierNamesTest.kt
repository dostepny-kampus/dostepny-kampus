/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.barrier

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.feature.map.CampusMapScreen
import io.github.dostepnykampus.feature.map.CampusMapUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Nazwy znaków barier dla TalkBack na mapie V1. Wymagania: US1.3, NFR-18 */
@RunWith(RobolectricTestRunner::class)
class MapBarrierNamesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val stairs = barrier(Severity.BLOCKING, type = BarrierType.STAIRS_AT_ENTRANCE, symbol = "A-1")
    private val curb = barrier(Severity.HINDRANCE, type = BarrierType.CURB, symbol = null)
    private val untyped = barrier(Severity.ONLY_WITH_HELP, type = null, symbol = "C-13")

    /**
     * Wiersz: V1, znak bariery ma nazwę dla TalkBack, np. „Blokada: schody przy wejściu, budynek A-1”.
     *
     * Wymagania: NFR-18
     */
    @Test
    fun namesSigns() {
        compose.setContent { Screen() }

        compose.onNodeWithContentDescription("Blokada: schody przy wejściu, budynek A-1").assertExists()
        compose.onNodeWithContentDescription("Utrudnienie: krawężnik, poza budynkiem").assertExists()
        compose.onNodeWithContentDescription("Tylko z pomocą, budynek C-13").assertExists()
    }

    /** Nazwa wybranego znaku bariery zapowiada zaznaczenie. Wymagania: NFR-18 */
    @Test
    fun namesTheSelectedBarrier() {
        compose.setContent {
            DostepnyKampusTheme {
                BarrierDescriptions(barriers = ShownBarriers(listOf(stairs, curb)), selected = stairs.id)
            }
        }

        val selected = "Zaznaczona bariera: Blokada, schody przy wejściu, budynek A-1"
        compose.onNodeWithContentDescription(selected).assertExists()
        compose.onNodeWithContentDescription("Utrudnienie: krawężnik, poza budynkiem").assertExists()
    }

    /**
     * Wiersz: V1 z planem budynku A-1, TalkBack dopowiada „piętro nieznane” tylko barierze tego budynku bez piętra;
     *   bariera z numerem piętra budynku podstawowego ma piętro znane.
     *
     * Wymagania: NFR-18, US16.1, BR-14
     */
    @Test
    fun namesUnknownFloorOnPlan() {
        val known = stairs.copy(id = "known", type = BarrierType.CURB, floor = SubmissionFloor(floorId = "P1"))
        val numbered = stairs.copy(id = "numbered", type = null, floor = SubmissionFloor(number = 2))
        val shown = ShownBarriers(listOf(stairs, known, numbered, untyped))
        compose.setContent {
            DostepnyKampusTheme {
                BarrierDescriptions(barriers = shown, planBuilding = "A-1")
            }
        }

        compose
            .onNodeWithContentDescription("Blokada: schody przy wejściu, budynek A-1, piętro nieznane")
            .assertExists()
        compose.onNodeWithContentDescription("Blokada: krawężnik, budynek A-1").assertExists()
        compose.onNodeWithContentDescription("Blokada, budynek A-1").assertExists()
        compose.onNodeWithContentDescription("Tylko z pomocą, budynek C-13").assertExists()
    }

    /**
     * Wiersz: czynność węzła bariery dla TalkBack otwiera jej arkusz, jak dotknięcie znaku.
     *
     * Wymagania: NFR-19, US1.5
     */
    @Test
    fun opensSheetFromNode() {
        val opened = mutableListOf<String>()
        val shown = ShownBarriers(listOf(stairs))
        compose.setContent { DostepnyKampusTheme { BarrierDescriptions(barriers = shown, onOpen = { opened += it }) } }

        compose
            .onNodeWithContentDescription("Blokada: schody przy wejściu, budynek A-1")
            .performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("arkusz bariery z węzła", listOf(stairs.id), opened)
    }

    /** Wiersz: mapa nad małą kartą, TalkBack nie czyta mapy pod kartą. Wymagania: NFR-19 */
    @Test
    fun hidesNamesUnderCard() {
        compose.setContent { Screen(sheet = 300.dp) }

        compose.onNodeWithContentDescription("Blokada: schody przy wejściu, budynek A-1").assertDoesNotExist()
    }

    /**
     * Wiersz: okno 640 × 360 dp, „Legenda” na cały ekran zamiast mapy, a TalkBack nie czyta barier mapy pod nią.
     *
     * Wymagania: NFR-18, NFR-22
     */
    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun hidesNamesUnderFullPanel() {
        compose.setContent { Screen() }
        compose.onNodeWithContentDescription("Blokada: schody przy wejściu, budynek A-1").assertExists()

        compose.onNodeWithContentDescription("Legenda i źródła mapy").performClick()

        compose.onNodeWithContentDescription("Blokada: schody przy wejściu, budynek A-1").assertDoesNotExist()
    }

    @Composable
    private fun Screen(sheet: Dp = 0.dp) {
        DostepnyKampusTheme {
            CampusMapScreen(
                state = CampusMapUiState(isListSaved = false, barriers = listOf(stairs, curb, untyped)),
                onListChange = {},
                onSearch = {},
                onBuildingClick = {},
                contentPadding = PaddingValues(bottom = sheet),
                mapView = { _, _, _, _, _, _, _, _, _, _ -> },
            )
        }
    }

    private fun barrier(severity: Severity, type: BarrierType?, symbol: String?) =
        AcceptedBarrier(
            id = severity.name,
            location = GeoPoint(longitude = 0.0, latitude = 0.0),
            severity = severity,
            type = type,
            buildingSymbol = symbol,
            verifiedAt = null,
        )
}
