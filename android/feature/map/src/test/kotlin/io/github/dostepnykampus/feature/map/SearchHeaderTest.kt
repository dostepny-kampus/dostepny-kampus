/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.area.AreaOrder
import io.github.dostepnykampus.feature.map.building.BuildingSearch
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

private val ScreenName = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, TITLE)

/**
 * Nagłówek V1 w niskim oknie: jeden wiersz z polem symbolu i „Pokaż listę”, bez napisu „Mapa kampusu”, który
 * TalkBack podaje jako nazwę ekranu. W oknie co najmniej 480 dp wysokości tytuł zostaje nad polem.
 *
 * Wymagania: US1, US1.1, NFR-18, NFR-19, NFR-20
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-xhdpi")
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

    private fun assertOneRow() {
        compose.onNodeWithText(TITLE).assertDoesNotExist()
        compose.onNode(ScreenName).assertExists()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        val toggle = compose.onNodeWithText(SHOW_LIST).getBoundsInRoot()
        assertTrue("przełącznik obok pola: $field, $toggle", toggle.left >= field.right)
        assertTrue("w jednym wierszu: $field, $toggle", toggle.top < field.bottom && toggle.bottom > field.top)
    }

    private fun show(isList: Boolean = false) {
        compose.setContent {
            DostepnyKampusTheme {
                CampusSearch(
                    ui =
                        CampusMapUiState(
                            catalog = BuildingCatalog(emptyList(), entrances = emptyList(), attribution = ""),
                            search = BuildingSearch(),
                        ),
                    onSearch = {},
                    isList = isList,
                    areas = AreaOrder(emptyList()),
                    onListChange = {},
                    onBuildingClick = {},
                )
            }
        }
    }
}
