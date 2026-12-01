/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.layout.SideSheetWidth
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.room.RoomCard
import io.github.dostepnykampus.feature.map.room.RoomCardFixtures
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val HEADER = "Wejście"

private const val TAGS = """"entrance":"main","wheelchair":"yes""""

private val ENTRANCE = entranceFeature(symbol = "C-13", id = "node/1", tags = TAGS)

private val ZoomIn = hasContentDescription("Powiększ")

private const val AREA_SWITCH = "Zmień teren"

/**
 * Arkusz znaku, karta sali, „Teren” i „Legenda” z boku w szerokim oknie, gdy obok zostaje co najmniej 320 dp mapy, np.
 * w telefonie w poziomie: arkusz stoi przy prawej krawędzi, a mapa obok zachowuje przyciski i podpis OSM.
 *
 * Wymagania: NFR-19, NFR-22, NFR-51, NFR-53
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-xhdpi")
class SideSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val map = TouchableMap()

    /** Wiersz: okno 800 × 360 dp → arkusz wejścia z boku, przyciski mapy na wolnej mapie obok arkusza. */
    @Test
    fun showsEntranceBesideMap() {
        start()
        compose.runOnIdle { map.touchSign(TouchSign.ENTRANCE, "node/1") }

        compose.onNodeWithText(HEADER).assertIsFocused()
        val width = compose.onRoot().getBoundsInRoot().right
        val sheetStart = width - SideSheetWidth
        val header = compose.onNodeWithText(HEADER).getBoundsInRoot()
        val zoom = compose.onNode(ZoomIn).getBoundsInRoot()
        assertTrue("nagłówek w arkuszu z boku: $header", header.left >= sheetStart)
        assertTrue("przyciski mapy obok arkusza: $zoom", zoom.right <= sheetStart)
        compose.onNode(hasText("© OpenStreetMap", substring = true)).assertExists()
    }

    /** Wiersz: „Zamknij” zamyka arkusz z boku, a mapa wraca na całą szerokość. */
    @Test
    fun givesMapBackOnClose() {
        start()
        compose.runOnIdle { map.touchSign(TouchSign.ENTRANCE, "node/1") }
        compose.onNodeWithText("Zamknij").performClick()

        compose.onNodeWithText(HEADER).assertDoesNotExist()
        val width = compose.onRoot().getBoundsInRoot().right
        val zoom = compose.onNode(ZoomIn).getBoundsInRoot()
        assertTrue("przyciski mapy przy prawej krawędzi: $zoom", zoom.right > width - SideSheetWidth + 1.dp)
    }

    /** Zrzut V1 w poziomie z arkuszem wejścia z boku, do porównania z makietą. Wymagania: NFR-22 */
    @Test
    fun matchesLandscapeMockup() {
        start()
        compose.runOnIdle { map.touchSign(TouchSign.ENTRANCE, "node/1") }

        compose.onNodeWithText(HEADER).assertExists()
        compose.onRoot().captureRoboImage()
    }

    /** Wiersz: okno 800 × 360 dp, karta sali → karta z boku mapy, przyciski mapy na wolnej mapie obok; zrzut. */
    @Test
    fun showsRoomBesideMap() {
        val model = testMapViewModel(repository = unitSquareCatalog(symbol = "C-13"))
        val room = OpenRoom(card = RoomCard(found = RoomCardFixtures.FOUND, way = null), onClose = {}, onStep = {})
        compose.setContent {
            DostepnyKampusTheme {
                val state by model.uiState.collectAsState()
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    mapView = map.view,
                    room = room,
                )
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }

        val sheetStart = compose.onRoot().getBoundsInRoot().right - SideSheetWidth
        val title = compose.onNodeWithText("Sala 329").getBoundsInRoot()
        val zoom = compose.onNode(ZoomIn).getBoundsInRoot()
        assertTrue("karta sali z boku: $title", title.left >= sheetStart)
        assertTrue("przyciski mapy obok karty: $zoom", zoom.right <= sheetStart)
        compose.onRoot().captureRoboImage()
    }

    /**
     * Wiersz: okno 800 × 360 dp, karta sali otwarta od początku, bez nagłówka V1 na ekranie wcześniej → przycisku
     * terenu nie ma; po „Zamknij” karty sali przycisk wraca. Wymagania: N2, N4
     */
    @Test
    fun hidesAreaUnderRoomFromStart() {
        val model = testMapViewModel(repository = unitSquareCatalog(symbol = "C-13"))
        compose.setContent {
            DostepnyKampusTheme {
                val state by model.uiState.collectAsState()
                var isRoomOpen by remember { mutableStateOf(true) }
                val card = RoomCard(found = RoomCardFixtures.FOUND, way = null)
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    mapView = map.view,
                    room = OpenRoom(card = card, onClose = { isRoomOpen = false }, onStep = {}).takeIf { isRoomOpen },
                )
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }
        compose.onNodeWithText("Sala 329").assertExists()

        compose.onAllNodesWithContentDescription(AREA_SWITCH, substring = true).assertCountEquals(0)
        compose.onNodeWithText("Zamknij").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription(AREA_SWITCH, substring = true).assertCountEquals(1)
    }

    /** Wiersz: okno 800 × 360 dp, przycisk terenu → „Teren na mapie” z boku mapy, przyciski mapy obok. */
    @Test
    fun showsAreaPanelBesideMap() {
        start()
        compose.onNode(hasContentDescription("Zmień teren", substring = true)).performClick()

        assertBesideMap(header = "Teren na mapie")
    }

    /** Wiersz: okno 800 × 360 dp, „ⓘ” → „Legenda” z boku mapy, przyciski mapy obok. */
    @Test
    fun showsLegendBesideMap() {
        start()
        compose.onNode(hasContentDescription("Legenda i źródła mapy")).performClick()

        assertBesideMap(header = "Legenda")
    }

    /**
     * Wiersz: okno 914 × 411 dp, arkusz wejścia, „Legenda” i „Teren na mapie” otwierane i zamykane z boku → widok
     * mapy ma cały czas szerokość okna, bo arkusz z boku leży nad mapą.
     *
     * Wymagania: NFR-51, NFR-53
     */
    @Test
    @Config(qualifiers = "w914dp-h411dp-xhdpi")
    fun keepsMapSizeUnderSideSheets() {
        start()
        compose.runOnIdle { map.touchSign(TouchSign.ENTRANCE, "node/1") }
        closeSheet()
        compose.onNode(hasContentDescription("Legenda i źródła mapy")).performClick()
        closeSheet()
        compose.onNode(hasContentDescription("Zmień teren", substring = true)).performClick()
        closeSheet()

        val window = compose.onRoot().fetchSemanticsNode().size
        assertEquals("widok mapy na całą szerokość okna", listOf(window.width), map.sizes.map { it.width }.distinct())
    }

    /**
     * Wiersz: okno 914 × 411 dp, karta budynku C-13 z boku → kamera stawia budynek na środku wolnej części mapy:
     * prawe dopełnienie kamery to szerokość karty, a środek widoku stoi w budynku.
     *
     * Wymagania: NFR-51, US2.8
     */
    @Test
    @Config(qualifiers = "w914dp-h411dp-xhdpi")
    fun centersBuildingBesideCard() {
        val model = testMapViewModel(repository = unitSquareCatalog(symbol = "C-13"))
        compose.setContent {
            DostepnyKampusTheme {
                val state by model.uiState.collectAsState()
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    focus = MapFocus.Building(symbol = "C-13"),
                    mapView = map.view,
                    content = { Box(Modifier.fillMaxHeight().width(SideSheetWidth)) },
                )
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }
        compose.waitForIdle()

        val (move, inset) = checkNotNull(map.camera)
        val center = move.camera.center
        assertEquals("prawe dopełnienie: karta z boku", SideSheetWidth.value * 2.0, inset.end, 1.0)
        assertEquals("środek widoku w budynku: $center", 0.5, center.longitude, 0.2)
        assertEquals("środek widoku w budynku: $center", 0.5, center.latitude, 0.2)
    }

    private fun closeSheet() {
        compose.onNodeWithText("Zamknij").performClick()
        compose.waitForIdle()
    }

    private fun assertBesideMap(header: String) {
        val sheetStart = compose.onRoot().getBoundsInRoot().right - SideSheetWidth
        val title = compose.onNodeWithText(header).getBoundsInRoot()
        val zoom = compose.onNode(ZoomIn).getBoundsInRoot()
        assertTrue("„$header” z boku: $title", title.left >= sheetStart)
        assertTrue("przyciski mapy obok panelu: $zoom", zoom.right <= sheetStart)
    }

    private fun start() {
        val choice = TestMapListChoice().apply { savedChoice.value = false }
        val repository = unitSquareCatalog(symbol = "C-13", entrances = listOf(ENTRANCE))
        compose.showMap(viewModel = testMapViewModel(repository = repository, choice = choice), map = map.view)
    }
}
