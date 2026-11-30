/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.plan.SIGN_PLAN
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TOILET = "Toaleta dostosowana"

/**
 * Znak planu zaznaczony z karty budynku: V1 z planem piętra, pinezką pod znakiem i arkuszem znaku; „Wstecz” wraca
 * do karty, „Zamknij” zostawia mapę bez karty, na widoku zastępczym mapy.
 *
 * Wymagania: US16.1, US4.6, NFR-19
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MapPlanSignFocusTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val returned = mutableListOf<String>()
    private val map = TouchableMap()
    private var plan by mutableStateOf<ShownPlan?>(SIGN_PLAN)

    /** Wiersz: V2 → V1, toaleta parteru z karty A-1 ma arkusz i pinezkę pod znakiem. */
    @Test
    fun opensSignSheetWithPin() {
        start(TOILET_FOCUS)

        compose.onNodeWithText(TOILET).assertExists()
        compose.runOnIdle { assertEquals("pinezka pod znakiem", "wc", map.planSign) }
    }

    /** Wiersz: V1, „Wstecz” w arkuszu znaku z karty wraca do karty tego budynku. Wymagania: NFR-15 */
    @Test
    fun backReturnsToCard() {
        start(TOILET_FOCUS)
        compose.onNodeWithText(TOILET).assertExists()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText(TOILET).assertDoesNotExist()
        compose.runOnIdle { assertEquals("powrót do karty", listOf("A-1"), returned) }
    }

    /** Wiersz: V1, „Zamknij” w arkuszu znaku z karty zostawia mapę bez karty i arkusz nie wraca. */
    @Test
    fun closeLeavesMapWithoutCard() {
        start(TOILET_FOCUS)
        compose.onNodeWithText("Zamknij").performClick()

        compose.onNodeWithText(TOILET).assertDoesNotExist()
        compose.runOnIdle { assertEquals("bez karty i pinezki", emptyList<String>() to null, returned to map.planSign) }
    }

    /** Wiersz: „Pokaż na planie” bez znaku nie otwiera arkusza. */
    @Test
    fun planFocusOpensNoSheet() {
        start(MapFocus.Building("A-1", command = 1L, floor = "f0"))

        compose.onNodeWithText(TOILET).assertDoesNotExist()
        compose.runOnIdle { assertEquals("bez pinezki", null, map.planSign) }
    }

    /** Wiersz: arkusz schodów 1 piętra czeka, aż plan pokaże to piętro. */
    @Test
    fun waitsForSignFloor() {
        start(MapFocus.Building(symbol = "A-1", command = 1L, floor = "f1", sign = "schody"))
        compose.onNodeWithText("Schody").assertDoesNotExist()
        plan = SIGN_PLAN.copy(floor = "f1")

        compose.onNodeWithText("Schody").assertExists()
        compose.runOnIdle { assertEquals("pinezka pod schodami", "schody", map.planSign) }
    }

    private fun start(focus: MapFocus) {
        val viewModel =
            CampusMapViewModel(
                repository = unitSquareCatalog("A-1"),
                networkStatus = { flowOf(true) },
                mapListChoice = TestMapListChoice(),
                computeContext = UnconfinedTestDispatcher(),
                geometry = ::campusMapData,
            )
        compose.setContent {
            val state by viewModel.uiState.collectAsState()
            DostepnyKampusTheme {
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    mapView = map.view,
                    plan = plan,
                    focus = focus,
                    onCardReturn = { returned += it },
                )
            }
        }
        compose.waitUntil { viewModel.uiState.value.mapData != null }
        compose.waitForIdle()
    }

    private companion object {
        val TOILET_FOCUS = MapFocus.Building(symbol = "A-1", command = 1L, floor = "f0", sign = "wc")
    }
}
