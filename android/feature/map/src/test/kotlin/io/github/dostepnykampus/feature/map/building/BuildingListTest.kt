/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.geo.building.searchBuildings
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.area.AreaOrder
import io.github.dostepnykampus.feature.map.campus.MapArea
import io.github.dostepnykampus.feature.map.unitSquareBuilding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lista budynków V1 z nagłówkami terenów na budynkach testowych „Budynek testowy” (nie dane
 * PWr): mapa pokazuje teren „Wittigowo”, więc stoi on na liście pierwszy.
 *
 * Wymagania: US1.8, NFR-18, NFR-19
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class BuildingListTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val catalog =
        BuildingCatalog(
            buildings = listOf("A-1", "T-15", "C-13", "T-16").map(::unitSquareBuilding),
            entrances = emptyList(),
            attribution = "",
        )
    private val areas =
        AreaOrder(listOf(area("Wittigowo", "T-15", "T-16"), area("Kampus główny", "A-1", "C-13")))
    private val chosen = mutableListOf<String>()

    /**
     * Wiersz: V1, lista budynków ma nagłówki terenów z liczbą budynków, teren pokazany na mapie pierwszy; nagłówek
     * jest nagłówkiem dla TalkBack.
     * Scenariusz (częściowo): przegladanie-mapy.feature: Lista budynków jest podzielona na tereny
     *
     * Wymagania: US1.8, NFR-18, NFR-19
     */
    @Test
    fun ordersAreaHeadings() {
        compose.setContent { List(query = "") }
        val first = compose.onNodeWithContentDescription("Wittigowo, 2 budynki")
        val second = compose.onNodeWithContentDescription("Kampus główny, 2 budynki")
        first.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        second.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        val building = compose.onNodeWithContentDescription("Budynek testowy, Budynek T-16").getUnclippedBoundsInRoot()
        assertTrue(first.getUnclippedBoundsInRoot().bottom <= building.top)
        assertTrue(building.bottom <= second.getUnclippedBoundsInRoot().top)
    }

    /**
     * Wiersz: V1, lista otwiera się od początku także wtedy, gdy tereny przychodzą po budynkach: nagłówek pierwszego
     *   terenu stoi w całości w liście, a nie nad jej górną krawędzią.
     *
     * Wymagania: US1.1, US1.8, NFR-19
     */
    @Test
    fun startsAtTopWhenAreasArrive() {
        val shown = mutableStateOf(AreaOrder(emptyList()))
        compose.setContent {
            DostepnyKampusTheme {
                BuildingList(
                    catalog = catalog,
                    query = "",
                    search = BuildingSearch(),
                    areas = shown.value,
                    onBuildingClick = {},
                )
            }
        }
        compose.waitForIdle()

        shown.value = areas

        val heading = compose.onNodeWithContentDescription("Wittigowo, 2 budynki").getUnclippedBoundsInRoot()
        assertTrue("nagłówek nad górną krawędzią listy: ${heading.top}", heading.top >= 0.dp)
    }

    /**
     * Wiersz: V1, wpisany symbol zawęża listę, a teren bez pasującego budynku nie ma nagłówka.
     *
     * Wymagania: US1.8, NFR-19
     */
    @Test
    fun dropsEmptyAreaOnQuery() {
        compose.setContent { List(query = "c13") }
        compose.onNodeWithContentDescription("Kampus główny, 2 budynki").assertExists()
        compose.onNodeWithContentDescription("Wittigowo, 2 budynki").assertDoesNotExist()
        compose.onNodeWithContentDescription("Budynek testowy, Budynek T-15").assertDoesNotExist()
    }

    /** Wiersz: V1, budynek z innego terenu na liście zgłasza swój symbol. Wymagania: US1.8 */
    @Test
    fun reportsBuildingClick() {
        compose.setContent { List(query = "") }
        compose.onNodeWithContentDescription("Budynek testowy, Budynek A-1").performClick()
        assertEquals(listOf("A-1"), chosen)
    }

    @Test
    fun matchesLightThemeMockup() {
        compose.setContent { List(query = "") }
        compose.onRoot().captureRoboImage()
    }

    @Composable
    private fun List(query: String) {
        DostepnyKampusTheme {
            BuildingList(
                catalog = catalog,
                query = query,
                search = BuildingSearch(query, searchBuildings(query, catalog.buildings)),
                areas = areas,
                onBuildingClick = { chosen += it },
            )
        }
    }

    private fun area(name: String, vararg symbols: String) =
        MapArea(name, symbols.toList(), CampusBounds(west = 0.0, south = 0.0, east = 1.0, north = 1.0))
}
