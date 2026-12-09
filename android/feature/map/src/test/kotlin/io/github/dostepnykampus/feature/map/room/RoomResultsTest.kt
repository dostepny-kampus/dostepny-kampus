/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.room

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.geo.parseGeoArea
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.room.FoundRoom
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.feature.map.CampusMapUiState
import io.github.dostepnykampus.feature.map.CampusSearch
import io.github.dostepnykampus.feature.map.area.AreaOrder
import io.github.dostepnykampus.feature.map.building.BuildingSearch
import io.github.dostepnykampus.feature.map.building.MissingRoom
import io.github.dostepnykampus.feature.map.building.isRoomNumberOnly
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Wyniki sal pod polem szukaj V1 na salach testowych (nie dane PWr): serwer podaje sale budynku „A-1”, sam numer
 * „329” daje sale o tym numerze z kilku budynków, a numer bez sal w żadnym budynku daje prośbę o budynek.
 *
 * Wymagania: US18.1, NFR-17, NFR-18
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class RoomResultsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val chosen = mutableListOf<FoundRoom>()
    private val opened = mutableListOf<String>()

    /**
     * Wiersz: V1, wyniki sal stoją w kolejności z serwera, a każdy ma symbol budynku, numer, rodzaj i piętro.
     * Scenariusz: szukanie-sali.feature: Symbol budynku i cyfra podpowiadają sale tego budynku
     */
    @Test
    fun listsRoomsInServerOrder() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 3")
        val tops =
            ROOMS.map { found ->
                val row = compose.onNodeWithContentDescription(label = "Sala ${found.number},", substring = true)
                row.fetchSemanticsNode().boundsInRoot.top
            }
        assertEquals("Kolejność sal inna niż z serwera", tops.sorted(), tops)
        compose.onNodeWithContentDescription("Sala 329, budynek A-1, sala wykładowa, 2 piętro").assertExists()
        compose.onNodeWithText("Sala wykładowa · 2\u00A0piętro", useUnmergedTree = true).assertExists()
    }

    /** Wiersz: V1, rodzaju „Inne” wynik nie ma, zostaje samo piętro. Wymagania: US18.1 */
    @Test
    fun skipsOtherFunction() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 3")
        compose.onNodeWithContentDescription("Sala 301, budynek A-1, 2 piętro").assertExists()
        compose.onNodeWithText("2\u00A0piętro", useUnmergedTree = true).assertExists()
    }

    /** Wiersz: V1, dotknięcie wyniku sali wybiera tę salę. Wymagania: US18.1, NFR-17 */
    @Test
    fun choosesTappedRoom() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 3")
        compose.onNodeWithContentDescription("Sala 314, budynek A-1, pracownia komputerowa, 2 piętro").performClick()
        assertEquals("Wybrana inna sala", listOf("314"), chosen.map { it.room.number })
    }

    /**
     * Wiersz: V1, sam numer sali daje sale o tym numerze ze wszystkich budynków, każdą z symbolem budynku.
     * Wymagania: US18.1, NFR-17
     */
    @Test
    fun listsNumberInAllBuildings() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("329")
        compose.onNodeWithContentDescription("Sala 329, budynek A-1, sala wykładowa, 2 piętro").assertExists()
        compose.onNodeWithContentDescription("Sala 329, budynek L-1, gabinet, 3 piętro").assertExists()
        compose.onNodeWithText("Dopisz budynek", substring = true).assertDoesNotExist()
    }

    /**
     * Wiersz: V1, sam numer sali bez sal w danych daje prośbę o budynek zamiast „Nie znaleźliśmy budynku”.
     * Scenariusz: szukanie-sali.feature: Sam numer sali bez wyników prosi o dopisanie budynku
     */
    @Test
    fun asksForBuildingSymbol() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("999")
        compose.onNodeWithText("Dopisz budynek do numeru sali. Na przykład: A-1 329.").assertExists()
        compose.onNodeWithText("Nie znaleźliśmy", substring = true).assertDoesNotExist()
    }

    /**
     * Wiersz: V1, sali, której nie ma w danych budynku, zdanie o sali i wiersz budynku, bez „Nie znaleźliśmy”.
     * Scenariusz (przykład: dane PWr budynku A-1 nie mają sali 999): szukanie-sali.feature:
     *   Bez sali w danych albo bez drogi bez schodów aplikacja mówi to zdaniem
     */
    @Test
    fun namesMissingRoomWithBuilding() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 999")
        compose.onNodeWithText("W danych PWr budynku A-1 nie ma sali 999.").assertExists()
        compose.onNodeWithText("Budynek A-1", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Nie znaleźliśmy", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Budynek A-1").performClick()
        assertEquals("Wiersz budynku nie otworzył budynku A-1", listOf("A-1"), opened)
    }

    /**
     * Wiersz: widok listy V1, „A-1 329” daje wynik sali, a dotknięcie go wybiera tę salę.
     * Wymagania: US18.1, NFR-19
     */
    @Test
    fun listsRoomInBuildingList() {
        compose.setContent { Search(isList = true) }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 329")
        compose.onNodeWithContentDescription("Sala 329, budynek A-1, sala wykładowa, 2 piętro").performClick()
        assertEquals("Wybrana inna sala", listOf("329"), chosen.map { it.room.number })
    }

    /** Zrzut wyników sal, motyw jasny. */
    @Test
    fun matchesLightMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 3")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: wyniki sal, motyw ciemny. */
    @Test
    @Config(qualifiers = "+night")
    fun matchesDarkMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 3")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: wyniki sal, czcionka 200%. */
    @Test
    @Config(fontScale = 2f)
    fun matchesLargeFontMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 3")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: sam numer sali z salami kilku budynków, motyw jasny. */
    @Test
    fun matchesNumberLightMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("329")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: sam numer sali z salami kilku budynków, motyw ciemny. */
    @Test
    @Config(qualifiers = "+night")
    fun matchesNumberDarkMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("329")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: sam numer sali z salami kilku budynków, czcionka 200%. */
    @Test
    @Config(fontScale = 2f)
    fun matchesNumberLargeFontMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("329")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: prośba o dopisanie budynku, motyw jasny. */
    @Test
    fun matchesAskLightMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("999")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: prośba o dopisanie budynku, motyw ciemny. */
    @Test
    @Config(qualifiers = "+night")
    fun matchesAskDarkMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("999")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: prośba o dopisanie budynku, czcionka 200%. */
    @Test
    @Config(fontScale = 2f)
    fun matchesAskLargeFontMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("999")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: brak sali w danych budynku, motyw jasny. */
    @Test
    fun matchesMissingLightMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 999")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: brak sali w danych budynku, motyw ciemny. */
    @Test
    @Config(qualifiers = "+night")
    fun matchesMissingDarkMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 999")
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut: brak sali w danych budynku, czcionka 200%. */
    @Test
    @Config(fontScale = 2f)
    fun matchesMissingLargeFontMockup() {
        compose.setContent { Search() }
        compose.onNode(hasSetTextAction()).performTextInput("A-1 999")
        compose.onRoot().captureRoboImage()
    }

    @Composable
    private fun Search(isList: Boolean = false) {
        var search by remember { mutableStateOf(BuildingSearch()) }
        DostepnyKampusTheme {
            CampusSearch(
                ui =
                    CampusMapUiState(
                        catalog = BuildingCatalog(buildings = emptyList(), entrances = emptyList(), attribution = ""),
                        search = search,
                    ),
                onSearch = { query -> search = searchFor(query) },
                isList = isList,
                areas = AreaOrder(emptyList()),
                onListChange = {},
                onBuildingClick = { opened += it },
                onRoomClick = { chosen += it },
            )
        }
    }

    private companion object {
        val SECOND = Floor(id = "a1-2", label = "2 piętro", order = 2)
        val BUILDING_A1 =
            Building(
                symbol = "A-1",
                name = null,
                outline = parseGeoArea("""{"type":"Polygon","coordinates":[[[0,0],[1,0],[1,1],[0,0]]]}"""),
            )
        val ROOMS =
            listOf("301" to "Inne", "314" to "Pracownia komputerowa", "329" to "Sala wykładowa").map { (number, kind) ->
                FoundRoom(building = "A-1", floor = SECOND, room = room(number = number, function = kind))
            }

        val NUMBERED =
            listOf(
                Triple("A-1", SECOND, "Sala wykładowa"),
                Triple("C-3", third("c3"), "Gabinet"),
                Triple("C-6", third("c6"), "Laboratorium"),
                Triple("L-1", third("l1"), "Gabinet"),
            ).map { (building, floor, kind) ->
                FoundRoom(building = building, floor = floor, room = room(number = "329", function = kind))
            }

        val FoundRoom.number: String get() = room.number.orEmpty()

        fun third(building: String): Floor = Floor(id = "$building-3", label = "3 piętro", order = 3)

        fun searchFor(query: String): BuildingSearch {
            val numbered = NUMBERED.takeIf { query.trim() == "329" }.orEmpty()
            val isMissing = isRoomNumberOnly(query) && numbered.isEmpty()
            val missing = MissingRoom(building = BUILDING_A1, number = "999").takeIf { query == "A-1 999" }
            val rooms =
                when {
                    numbered.isNotEmpty() -> numbered
                    isMissing || missing != null || query.isBlank() -> emptyList()
                    else -> ROOMS
                }
            return BuildingSearch(
                query = query,
                buildings = emptyList(),
                rooms = rooms,
                isBuildingMissing = isMissing,
                missingRoom = missing,
            )
        }

        fun room(number: String, function: String): Room {
            val corner = GeoPoint(longitude = 17.06, latitude = 51.11)
            return Room(
                id = "a1-$number",
                number = number,
                function = function,
                category = RoomCategory.CLASSROOM,
                geometry = GeoPolygon(listOf(listOf(corner, corner, corner, corner))),
                labelPoint = corner,
                isLabelled = true,
            )
        }
    }
}
