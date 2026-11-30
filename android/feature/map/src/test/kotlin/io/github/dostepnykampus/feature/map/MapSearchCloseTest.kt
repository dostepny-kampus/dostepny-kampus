/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.coroutines.EmptyCoroutineContext

/** Pole „Szukaj” V1 nad widokiem zastępczym mapy, na budynku testowym C-13 (nie dane PWr). */
@RunWith(RobolectricTestRunner::class)
class MapSearchCloseTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val map =
        CampusMapView { _: CampusMapData, _, _, _, _, _, _, onBuildingsTouch, _, modifier: Modifier ->
            Box(modifier.testTag(MAP).clickable { onBuildingsTouch(listOf("C-13")) })
        }
    private val repository =
        BuildingCatalogRepository(ioContext = EmptyCoroutineContext) {
            """{"type":"FeatureCollection","attribution":"© OpenStreetMap contributors","features":[""" +
                """{"type":"Feature","properties":{"kind":"building","symbols":["C-13"]},"geometry":""" +
                """{"type":"Polygon","coordinates":[[[0,0],[1,0],[1,1],[0,0]]]}}]}"""
        }

    /**
     * Wiersz: V1 z otwartą klawiaturą. Dotknięcie mapy pod podpowiedziami zdejmuje fokus z pola i chowa
     * podpowiedzi, a tekst w polu zostaje.
     *
     * Wymagania: US3.1, NFR-17
     */
    @Test
    fun mapTouchClosesSearch() {
        compose.showMap(viewModel = testMapViewModel(repository), map = map)
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("C")
        field.assertIsFocused()
        compose.onNode(hasContentDescription("Budynek C-13") and hasClickAction()).assertExists()
        compose.onNodeWithTag(MAP).performTouchInput {
            down(percentOffset(x = 0.5f, y = 0.9f))
            up()
        }

        field.assertIsNotFocused()
        field.assertTextEquals("C", includeEditableText = true)
        compose.onNode(hasContentDescription("Budynek C-13") and hasClickAction()).assertDoesNotExist()
    }

    /**
     * Wiersz: V1 z otwartymi podpowiedziami. Dotknięcie konturu budynku tylko zamyka klawiaturę i podpowiedzi,
     *   a nie otwiera budynku; dopiero drugie dotknięcie go otwiera.
     *
     * Wymagania: US3.1, NFR-17
     */
    @Test
    fun firstTouchOnlyCloses() {
        val opened = mutableListOf<String>()
        compose.showMap(viewModel = testMapViewModel(repository), map = map, onBuildingClick = { opened += it })
        compose.onNode(hasSetTextAction()).performTextInput("C")
        compose.onNodeWithTag(MAP).performTouchInput { click(percentOffset(x = 0.5f, y = 0.9f)) }

        compose.runOnIdle { assertEquals("Pierwsze dotknięcie nie otwiera budynku", emptyList<String>(), opened) }
        compose.onNode(hasSetTextAction()).assertIsNotFocused()
        compose.onNodeWithTag(MAP).performTouchInput { click(percentOffset(x = 0.5f, y = 0.9f)) }
        compose.runOnIdle { assertEquals("Drugie dotknięcie otwiera budynek", listOf("C-13"), opened) }
    }

    /** Wolne miejsce listy chowa klawiaturę po dotknięciu. Wymagania: US3.1, NFR-17, NFR-19 */
    @Test
    fun blankListTapClosesSearch() {
        showList()
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("C-13")
        field.assertIsFocused()
        compose.onRoot().performTouchInput {
            swipe(start = percentOffset(x = 0.5f, y = 0.9f), end = percentOffset(x = 0.5f, y = 0.6f))
        }
        field.assertIsFocused()
        compose.onRoot().performTouchInput { click(percentOffset(x = 0.5f, y = 0.9f)) }

        field.assertIsNotFocused()
        field.assertTextEquals("C-13", includeEditableText = true)
        compose.onNode(listCard).assertExists()
    }

    /** Wiersz listy otwiera budynek, gdy pole szukaj ma fokus. Wymagania: US3.1, NFR-19 */
    @Test
    fun firstListTapOpensBuilding() {
        val opened = mutableListOf<String>()
        showList(onBuildingClick = { opened += it })
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("C-13")
        field.assertIsFocused()
        compose.onNode(listCard).performTouchInput { click() }

        field.assertIsNotFocused()
        compose.runOnIdle { assertEquals("Pierwsze dotknięcie wiersza otwiera budynek", listOf("C-13"), opened) }
    }

    private fun showList(onBuildingClick: (String) -> Unit = {}) {
        val choice = TestMapListChoice().apply { savedChoice.value = true }
        compose.showMap(viewModel = testMapViewModel(repository, choice), map = map, onBuildingClick = onBuildingClick)
    }

    private companion object {
        val listCard = hasContentDescription("Budynek C-13, Brak danych o wejściach") and hasClickAction()
        const val MAP = "mapa"
    }
}
