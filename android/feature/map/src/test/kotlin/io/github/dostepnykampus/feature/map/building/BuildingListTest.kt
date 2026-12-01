/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.geo.building.searchBuildings
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.feature.map.area.AreaOrder
import io.github.dostepnykampus.feature.map.barrier.KnownBarriers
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
            entrances = listOf(CESARSKIE, NIEDOSTEPNE, DOSTEPNE),
            attribution = "",
            detailed = setOf("A-1", "T-15", "C-13", "T-16"),
            hasServerList = true,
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
        val building =
            compose
                .onNodeWithContentDescription("Budynek testowy, Budynek T-16, Wejście dostępne")
                .getUnclippedBoundsInRoot()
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
        compose
            .onNodeWithContentDescription("Budynek testowy, Budynek T-15, Brak wejścia dostępnego")
            .assertDoesNotExist()
    }

    /** Wiersz: V1, budynek z innego terenu na liście zgłasza swój symbol. Wymagania: US1.8 */
    @Test
    fun reportsBuildingClick() {
        compose.setContent { List(query = "") }
        compose.onNodeWithContentDescription("Budynek testowy, Budynek A-1, Wejście dostępne").performClick()
        assertEquals(listOf("A-1"), chosen)
    }

    /**
     * Wiersz: V1, karta budynku na liście pokazuje bariery: uciążliwość, typ i miejsce w budynku; TalkBack czyta je
     * po nazwie.
     *
     * Wymagania: US2.5, NFR-19, NFR-18
     */
    @Test
    fun describesBarriersOnCard() {
        compose.setContent { List(query = "", barriers = KnownBarriers(listOf(STAIRS))) }
        val barrier = "Blokada: schody przy wejściu (Cesarskie, parter)"
        compose
            .onNodeWithContentDescription("Budynek testowy, Budynek A-1, Brak wejścia dostępnego, $barrier")
            .assertExists()
    }

    /** Wiersz: V1, budynek bez zgłoszeń przyjętych ma na liście „Brak zgłoszonych barier”. Wymagania: US2.5, US2.4 */
    @Test
    fun saysNoReportedBarriers() {
        compose.setContent { List(query = "", barriers = KnownBarriers(listOf(STAIRS))) }
        val spoken = "Budynek testowy, Budynek C-13, Brak danych o wejściach, Brak zgłoszonych barier"
        compose.onNodeWithContentDescription(spoken).assertExists()
    }

    /**
     * Wiersz: V1, bez danych o barierach karta na liście nie mówi nic o barierach.
     * Scenariusz: przegladanie-mapy.feature: Bez danych o barierach lista i karta budynku nic o barierach nie mówią
     *
     * Wymagania: US2.7, NFR-10
     */
    @Test
    fun saysNothingWithoutBarrierData() {
        compose.setContent { List(query = "", barriers = null) }
        compose.onNodeWithContentDescription("Budynek testowy, Budynek C-13, Brak danych o wejściach").assertExists()
    }

    @Test
    fun showsEntranceStatusOnCard() {
        compose.setContent { List(query = "") }
        val statuses =
            listOf(
                "T-16" to "Wejście dostępne",
                "T-15" to "Brak wejścia dostępnego",
                "C-13" to "Brak danych o wejściach",
            )
        statuses.forEach { (symbol, status) ->
            val card = hasContentDescription("Budynek testowy, Budynek $symbol, $status")
            compose
                .onNode(card)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertHasClickAction()
            compose.onNode(hasText(status) and hasAnyAncestor(card), useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText(status).assertDoesNotExist()
        }
    }

    /**
     * Wiersz: V1, reguła 14 dużej czcionki: na karcie znak budynku stoi nad nazwą, a wiersza „Budynek T-15” pod nazwą
     * nie ma; TalkBack czyta go dalej.
     *
     * Wymagania: NFR-19, NFR-20
     */
    @Test
    @Config(fontScale = 2f)
    fun putsSymbolAboveNameAtLargeFont() {
        compose.setContent { List(query = "") }
        val card = hasContentDescription("Budynek testowy, Budynek T-15, Brak wejścia dostępnego")
        val badge = compose.onNode(hasText("T-15") and hasAnyAncestor(card), useUnmergedTree = true)
        val name = compose.onNode(hasText("Budynek testowy") and hasAnyAncestor(card), useUnmergedTree = true)
        val badgeBounds = badge.getUnclippedBoundsInRoot()
        val nameBounds = name.getUnclippedBoundsInRoot()
        assertTrue("znak nad nazwą", badgeBounds.bottom <= nameBounds.top)
        assertTrue("nazwa pod znakiem, nie obok niego", nameBounds.left < badgeBounds.right)
        compose.onNode(hasText("Budynek T-15") and hasAnyAncestor(card), useUnmergedTree = true).assertDoesNotExist()
    }

    /** Wiersz: V1, przy zwykłej czcionce pod nazwą stoi „Budynek T-15”. Wymagania: NFR-19 */
    @Test
    fun showsBuildingLineAtRegularFont() {
        compose.setContent { List(query = "") }
        val card = hasContentDescription("Budynek testowy, Budynek T-15, Brak wejścia dostępnego")
        compose.onNode(hasText("Budynek T-15") and hasAnyAncestor(card), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun matchesLightThemeMockup() {
        compose.setContent { List(query = "", barriers = KnownBarriers(listOf(STAIRS))) }
        compose.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-xhdpi")
    fun matchesLandscapeMockup() {
        compose.setContent { List(query = "", barriers = KnownBarriers(listOf(STAIRS))) }
        compose.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 2f)
    fun matchesLargeFontMockup() {
        compose.setContent { List(query = "", barriers = KnownBarriers(listOf(STAIRS))) }
        compose.onRoot().captureRoboImage()
    }

    @Composable
    private fun List(query: String, barriers: KnownBarriers? = null) {
        DostepnyKampusTheme {
            BuildingList(
                catalog = catalog,
                query = query,
                search = BuildingSearch(query, searchBuildings(query, catalog.buildings)),
                areas = areas,
                onBuildingClick = { chosen += it },
                barriers = barriers,
            )
        }
    }

    private fun area(name: String, vararg symbols: String) =
        MapArea(name, symbols.toList(), CampusBounds(west = 0.0, south = 0.0, east = 1.0, north = 1.0))

    private companion object {
        val CESARSKIE =
            Entrance(
                id = "a1-cesarskie",
                buildingSymbol = "A-1",
                name = "Cesarskie",
                isMain = true,
                type = null,
                location = GeoPoint(longitude = 0.5, latitude = 0.5),
                marking = EntranceMarking.ACCESSIBLE,
            )
        val NIEDOSTEPNE =
            CESARSKIE.copy(id = "t15", buildingSymbol = "T-15", marking = EntranceMarking.INACCESSIBLE)
        val DOSTEPNE = CESARSKIE.copy(id = "t16", buildingSymbol = "T-16")
        val STAIRS =
            AcceptedBarrier(
                id = "z1",
                location = GeoPoint(longitude = 0.5, latitude = 0.5),
                severity = Severity.BLOCKING,
                type = BarrierType.STAIRS_AT_ENTRANCE,
                buildingSymbol = "A-1",
                verifiedAt = null,
                entranceId = "a1-cesarskie",
                floor = SubmissionFloor(number = 0),
            )
    }
}
