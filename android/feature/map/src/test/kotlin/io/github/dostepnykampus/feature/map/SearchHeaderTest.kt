/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.area.AreaOrder
import io.github.dostepnykampus.feature.map.building.BuildingSearch
import io.github.dostepnykampus.feature.map.campus.MapArea
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TITLE = "Mapa kampusu"

private const val SHOW_LIST = "Pokaż listę"

private val EDGE = 40.dp

private const val LONG_LIST = 20

private val ScreenName = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, TITLE)

/**
 * Nagłówek V1 w niskim oknie: jeden wiersz z polem symbolu i „Pokaż listę”, bez napisu „Mapa kampusu”, który
 * TalkBack podaje jako nazwę ekranu. W oknie co najmniej 480 dp wysokości tytuł zostaje nad polem.
 *
 * Wymagania: US1, US1.1, NFR-18, NFR-19, NFR-20
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-xhdpi", sdk = [36])
class SearchHeaderTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Wiersz: okno 800 × 360 dp → pole i „Pokaż listę” w jednym wierszu, tytuł tylko jako nazwa ekranu. */
    @Test
    fun keepsOneRowInLowWindow() {
        show()

        assertOneRow()
    }

    /** Wiersz: okno 800 × 360 dp i czcionka 200% → nadal jeden wiersz w 25% wysokości okna. Wymagania: NFR-20 */
    @Test
    @Config(fontScale = 2f)
    fun keepsOneRowWithLargeFont() {
        show()

        assertOneRow()
        val header = compose.onNode(ScreenName).getBoundsInRoot()
        assertTrue("nagłówek w 25% z 360 dp: $header", header.bottom - header.top <= 90.dp)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    /**
     * Wiersz: okno 800 × 360 dp i czcionka 200% → pole i „Pokaż listę” na całą szerokość nad mapą, jak makieta
     * `p-v1-mapa`, a nie w węższej kolumnie pośrodku. Wymagania: US1.1, NFR-20, NFR-51
     */
    @Test
    @Config(fontScale = 2f)
    fun spansMapWidthInWideWindow() {
        show()

        assertFullWidth(SHOW_LIST)
    }

    /**
     * Wiersz: okno 800 × 360 dp i czcionka 200%, widok listy → pasek ma tę samą szerokość co nad mapą, więc
     * przełączenie widoku go nie zwęża. Wymagania: US1.1, NFR-20, NFR-51
     */
    @Test
    @Config(fontScale = 2f)
    fun keepsHeaderWidthInList() {
        show(isList = true)

        assertFullWidth("Pokaż mapę")
    }

    /**
     * Wiersz: okno 800 × 360 dp, widok listy → wiersz pola chowa się przy przewijaniu listy w dół i wraca przy
     * przewijaniu w górę. Wymagania: US1.1, NFR-52, NFR-22
     */
    @Test
    fun hidesFieldRowWhileListScrolls() {
        val symbols = (1..LONG_LIST).map { "A-$it" }
        val catalog = BuildingCatalog(symbols.map(::unitSquareBuilding), entrances = emptyList(), attribution = "")
        val area = MapArea("Kampus główny", symbols, CampusBounds(west = 0.0, south = 0.0, east = 1.0, north = 1.0))
        show(isList = true, catalog = catalog, areas = AreaOrder(listOf(area)))
        compose.onNodeWithText("Pokaż mapę").assertIsDisplayed()
        compose.onRoot().performTouchInput { swipeUp(startY = centerY, endY = top) }
        compose.waitForIdle()

        compose.onNodeWithText("Pokaż mapę").assertIsNotDisplayed()
        compose.onRoot().performTouchInput { swipeDown(startY = centerY, endY = bottom) }
        compose.waitForIdle()
        compose.onNodeWithText("Pokaż mapę").assertIsDisplayed()
    }

    /** Wiersz: okno 800 × 360 dp, widok mapy → przesunięcie palcem nie chowa wiersza pola. Wymagania: US1.1, NFR-22 */
    @Test
    fun keepsFieldRowOverMap() {
        show(isList = false)
        compose.onRoot().performTouchInput { swipeUp(startY = centerY, endY = top) }
        compose.waitForIdle()

        compose.onNodeWithText("Pokaż listę").assertIsDisplayed()
    }

    private fun assertFullWidth(toggleText: String) {
        val root = compose.onRoot().getBoundsInRoot()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        val toggle = compose.onNodeWithText(toggleText).getBoundsInRoot()
        assertTrue("pole od lewej krawędzi: $field", field.left - root.left <= EDGE)
        assertTrue("przełącznik przy prawej krawędzi: $toggle", root.right - toggle.right <= EDGE)
    }

    /** Wiersz: okno 360 × 800 dp → tytuł „Mapa kampusu” widoczny nad polem. */
    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun showsTitleInTallWindow() {
        show()

        val title = compose.onNodeWithText(TITLE).getBoundsInRoot()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        assertTrue("tytuł nad polem: $title, $field", title.bottom <= field.top)
    }

    /** Portret 100%: przycisk asystenta stoi obok pola wyszukiwania. Wymagania: US4.2, NFR-17 */
    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun showsCircleAssistantNextToFieldInPortrait() {
        var opened = false
        show(onAssistantClick = { opened = true })

        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        val button = compose.onNodeWithContentDescription("Otwórz asystenta głosowego")
        val bounds = button.getBoundsInRoot()
        assertTrue("asystent na prawo od pola: $field, $bounds", bounds.left >= field.right)
        button.performClick()
        assertTrue("kliknięcie powinno otworzyć asystenta", opened)
    }

    /** Portret 200%: pigułka Asystent stoi w wierszu „Pokaż listę”. Wymagania: US4.2, NFR-20 */
    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi", fontScale = 2f)
    fun showsPillAssistantInViewRowAtLargeFont() {
        show(onAssistantClick = {})

        val toggle = compose.onNodeWithText(SHOW_LIST).getBoundsInRoot()
        val pill = compose.onNodeWithText("Asystent").getBoundsInRoot()
        assertTrue("pigułka obok Pokaż listę: $toggle, $pill", pill.left >= toggle.right)
    }

    /** Poziomo: pigułka Asystent stoi między polem a „Pokaż listę” w jednym wierszu. Wymagania: US4.2 */
    @Test
    fun showsPillAssistantBetweenFieldAndToggleInLandscape() {
        show(onAssistantClick = {})

        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        val pill = compose.onNodeWithText("Asystent").getBoundsInRoot()
        val toggle = compose.onNodeWithText(SHOW_LIST).getBoundsInRoot()
        assertTrue(
            "kolejność pole → Asystent → Pokaż listę: $field, $pill, $toggle",
            pill.left >= field.right && toggle.left >= pill.right,
        )
    }

    private fun assertOneRow() {
        compose.onNodeWithText(TITLE).assertDoesNotExist()
        compose.onNode(ScreenName).assertExists()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        val toggle = compose.onNodeWithText(SHOW_LIST).getBoundsInRoot()
        assertTrue("przełącznik obok pola: $field, $toggle", toggle.left >= field.right)
        assertTrue("w jednym wierszu: $field, $toggle", toggle.top < field.bottom && toggle.bottom > field.top)
    }

    private fun show(
        isList: Boolean = false,
        catalog: BuildingCatalog = BuildingCatalog(emptyList(), entrances = emptyList(), attribution = ""),
        areas: AreaOrder = AreaOrder(emptyList()),
        onAssistantClick: (() -> Unit)? = null,
    ) {
        compose.setContent {
            DostepnyKampusTheme {
                CampusSearch(
                    ui = CampusMapUiState(catalog = catalog, search = BuildingSearch()),
                    onSearch = {},
                    isList = isList,
                    areas = areas,
                    onListChange = {},
                    onBuildingClick = {},
                    onAssistantClick = onAssistantClick,
                )
            }
        }
    }
}
