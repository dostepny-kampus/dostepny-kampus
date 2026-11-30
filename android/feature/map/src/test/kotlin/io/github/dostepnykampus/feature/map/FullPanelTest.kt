/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.campus.NO_SERVER
import io.github.dostepnykampus.feature.map.campus.campusMapData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TAGS = """"entrance":"main","wheelchair":"yes""""

private val ENTRANCE = entranceFeature(symbol = "C-13", id = "node/1", tags = TAGS)

private const val STAIRS = "Blokada: schody przy wejściu, budynek C-13"

private val BARRIER =
    AcceptedBarrier(
        id = "b1",
        location = GeoPoint(longitude = 0.5, latitude = 0.5),
        severity = Severity.BLOCKING,
        type = BarrierType.STAIRS_AT_ENTRANCE,
        buildingSymbol = "C-13",
        verifiedAt = null,
    )

/**
 * „Teren” i „Legenda” na cały ekran zamiast mapy w oknie, w którym obok arkusza z boku nie zostaje 320 dp mapy, np.
 * 640 × 360 dp: panel zakrywa mapę i pole wyszukiwania, a „Zamknij” w nagłówku panelu oddaje mapę.
 *
 * Wymagania: US1.4, US1.7, NFR-20, NFR-22
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w640dp-h360dp-xhdpi")
class FullPanelTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val map = TouchableMap()

    /** Wiersz: okno 640 × 360 dp, przycisk terenu → „Teren na mapie” na cały ekran, bez mapy i pola szukania. */
    @Test
    fun showsAreaPanelFullScreen() {
        start()
        compose.onNode(hasContentDescription("Zmień teren", substring = true)).performClick()

        assertFullScreen(header = "Teren na mapie")
        compose.onRoot().captureRoboImage()
    }

    /** Wiersz: okno 640 × 360 dp, „ⓘ” → „Legenda” na cały ekran, a „Zamknij” wraca do mapy. */
    @Test
    fun showsLegendFullScreen() {
        start()
        compose.onNode(hasContentDescription("Legenda i źródła mapy")).performClick()

        assertFullScreen(header = "Legenda")
        compose.onNodeWithText("Zamknij").performClick()
        compose.onNode(hasContentDescription("Powiększ")).assertIsDisplayed()
    }

    /**
     * Wiersz: okno 800 × 360 dp przy czcionce 200%: „Teren na mapie” na cały ekran z listą terenów i „Zamknij”
     *   z nazwą.
     */
    @Test
    @Config(qualifiers = "w800dp-h360dp-xhdpi", fontScale = 2f)
    fun showsLargeAreaPanel() {
        start()
        compose.onNode(hasContentDescription("Zmień teren", substring = true)).performClick()

        assertFullScreen(header = "Teren na mapie")
        compose.onNode(hasText("C-13", substring = true) and hasClickAction()).assertIsDisplayed()
        compose.onNode(hasText("Zamknij") and hasClickAction()).assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    /**
     * Wiersz: okno 640 × 360 dp przy czcionce 200%: nagłówek „Legenda” chowa się przy przewijaniu treści w dół
     *   i wraca przy przewijaniu w górę. Przeciągnięcie zaczyna się w treści, nie na „Przewiń w dół” pod nią.
     */
    @Test
    @Config(qualifiers = "w640dp-h360dp-xhdpi", fontScale = 2f)
    fun hidesLegendHeaderOnScroll() {
        start()
        compose.onNode(hasContentDescription("Legenda i źródła mapy")).performClick()
        compose.onNodeWithText("Legenda").assertIsDisplayed()
        compose.onRoot().performTouchInput { swipeUp(startY = centerY, endY = top) }
        compose.waitForIdle()

        compose.onNodeWithText("Legenda").assertIsNotDisplayed()
        compose.onRoot().performTouchInput { swipeDown(startY = top + height / 4, endY = bottom) }
        compose.waitForIdle()
        compose.onNodeWithText("Legenda").assertIsDisplayed()
    }

    /**
     * Wiersz: okno 640 × 360 dp, „Legenda” na cały ekran zamiast mapy: TalkBack nie czyta barier mapy pod nią,
     *   a nagłówek legendy jest dostępny.
     *
     * Wymagania: NFR-18, NFR-22
     */
    @Test
    fun hidesMapBarriersUnderLegend() {
        startWithBarrier()
        compose.onNodeWithContentDescription(STAIRS).assertExists()

        compose.onNode(hasContentDescription("Legenda i źródła mapy")).performClick()

        compose.onNodeWithContentDescription(STAIRS).assertDoesNotExist()
        compose.onNodeWithText("Legenda").assertIsDisplayed()
    }

    /**
     * Wiersz: okno 640 × 360 dp, „Teren na mapie” na cały ekran: bariery mapy poza TalkBack, panel dostępny.
     *
     * Wymagania: NFR-18, NFR-22
     */
    @Test
    fun hidesMapBarriersUnderAreaPanel() {
        startWithBarrier()

        compose.onNode(hasContentDescription("Zmień teren", substring = true)).performClick()

        compose.onNodeWithContentDescription(STAIRS).assertDoesNotExist()
        compose.onNodeWithText("Teren na mapie").assertIsDisplayed()
    }

    private fun startWithBarrier() {
        val viewModel =
            CampusMapViewModel(
                repository = unitSquareCatalog(symbol = "C-13", entrances = listOf(ENTRANCE)),
                networkStatus = { flowOf(true) },
                mapListChoice = TestMapListChoice().apply { savedChoice.value = false },
                computeContext = UnconfinedTestDispatcher(),
                geometry = ::campusMapData,
                server = NO_SERVER.copy(barriers = { listOf(BARRIER) }),
            )
        compose.showMap(viewModel = viewModel, map = map.view)
    }

    private fun assertFullScreen(header: String) {
        compose.onNodeWithText(header).assertIsDisplayed()
        compose.onNode(hasContentDescription("Powiększ")).assertDoesNotExist()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    private fun start() {
        val choice = TestMapListChoice().apply { savedChoice.value = false }
        val repository = unitSquareCatalog(symbol = "C-13", entrances = listOf(ENTRANCE))
        compose.showMap(viewModel = testMapViewModel(repository = repository, choice = choice), map = map.view)
    }
}
