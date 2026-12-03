/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.layout.SideSheetWidth
import io.github.dostepnykampus.core.map.camera.MapLimits
import io.github.dostepnykampus.core.map.camera.shiftedEast
import io.github.dostepnykampus.core.map.camera.shiftedNorth
import io.github.dostepnykampus.feature.map.CampusMapScreen
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.room.RoomCard
import io.github.dostepnykampus.feature.map.room.RoomCardFixtures
import io.github.dostepnykampus.feature.map.testMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val Card = 280.dp

private val TallCard = 420.dp

private const val SAME_DEGREES = 1e-7

private const val LANDSCAPE = "w914dp-h411dp-xhdpi"

private val Legend = hasClickAction() and hasContentDescription("Legenda i źródła mapy")

private val AreaButton = hasClickAction() and hasContentDescription("Zmień teren", substring = true)

/**
 * Obraz mapy V1 przy zmianie zasłonięcia po ustaleniu widoku: w pionie karta V2 rośnie i karta sali się zamyka,
 * w poziomie „Legenda”, „Teren na mapie” i karta V2 z boku otwierają się i zamykają nad mapą. Obraz mapy, czyli
 * punkt w środku całego widoku z powiększeniem, stoi; przyciski powiększają wokół środka wolnej części, a granice
 * kamery nie zależą od arkusza z boku. Prawdziwe dane PWr, prawdziwy sterownik kamery, udawana mapa.
 *
 * Wymagania: US2.8, US18.1, NFR-39, NFR-51, NFR-53, NFR-56
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class CoverPictureTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val camera = RecordedCamera()
    private var focus by mutableStateOf<MapFocus?>(null)
    private var cover by mutableStateOf(0.dp)
    private var room by mutableStateOf<OpenRoom?>(null)
    private var isCardBeside by mutableStateOf(false)
    private var shown = ""
    private val sideCard: @Composable () -> Unit = { Box(Modifier.fillMaxHeight().width(SideSheetWidth)) }

    /** Wiersz: karta V2 A-1 po ustaleniu widoku rośnie z 280 do 420 dp, a obraz mapy stoi. Wymagania: US2.8, NFR-56 */
    @Test
    fun keepsPictureWhenCardGrows() {
        showMap()
        openCard()

        change { cover = TallCard }

        assertPictureStays()
    }

    /** Wiersz: karta sali 329 w A-1 po ustaleniu widoku się zamyka, a obraz mapy stoi. Wymagania: US18.1, NFR-56 */
    @Test
    fun keepsPictureWhenRoomCardCloses() {
        showMap()
        val card = RoomCard(found = RoomCardFixtures.FOUND, way = null)
        change { room = OpenRoom(card = card, onClose = {}, onStep = {}) }
        camera.clear()

        change { room = null }

        assertPictureStays()
    }

    /**
     * Wiersz: przy karcie V2 A-1 „Powiększ” i „Pomniejsz” trzymają w miejscu punkt na środku wolnej części mapy
     * nad kartą. Wymagania: NFR-53, NFR-56
     */
    @Test
    fun zoomsAroundFreeCentre() {
        showMap()
        openCard()

        listOf("Powiększ", "Pomniejsz").forEach { button ->
            compose.onNode(hasClickAction() and hasContentDescription(button)).performClick()
            compose.waitForIdle()
        }

        assertTrue("Ruchy przycisków: ${camera.moves}", camera.moves.size == 2)
        camera.moves.forEach { call ->
            val before = call.before.shiftedNorth(Card.value / 2.0).center
            val after = call.after.shiftedNorth(Card.value / 2.0).center
            assertEquals("Szerokość środka wolnej części: $call", before.latitude, after.latitude, SAME_DEGREES)
            assertEquals("Długość środka wolnej części: $call", before.longitude, after.longitude, SAME_DEGREES)
        }
    }

    /** Wiersz: „ⓘ” otwiera „Legendę” z boku, „Zamknij” ją zamyka, a obraz mapy stoi. Wymagania: NFR-51, NFR-56 */
    @Test
    @Config(qualifiers = LANDSCAPE)
    fun keepsPictureUnderLegend() {
        showMap()

        openAndClose(Legend)

        assertPictureStays()
    }

    /**
     * Wiersz: przy otwartej „Legendzie” z boku „Powiększ” trzyma w miejscu punkt na środku części mapy obok
     * arkusza, w poprzek arkusza (oś pionową pod paskiem sprawdza [zoomsAroundFreeCentre]).
     *
     * Wymagania: NFR-51, NFR-53, NFR-56
     */
    @Test
    @Config(qualifiers = LANDSCAPE)
    fun zoomsBesideSheetCentre() {
        showMap()
        compose.onNode(Legend).performClick()
        compose.waitForIdle()
        camera.clear()

        compose.onNode(hasClickAction() and hasContentDescription("Powiększ")).performClick()
        compose.waitForIdle()

        val call = camera.moves.single()
        val before = call.before.shiftedEast(-SideSheetWidth.value / 2.0).center
        val after = call.after.shiftedEast(-SideSheetWidth.value / 2.0).center
        assertEquals("Długość środka obok arkusza: $call", before.longitude, after.longitude, SAME_DEGREES)
    }

    /** Wiersz: przycisk terenu otwiera „Teren na mapie” z boku i zamyka, a obraz mapy stoi. Wymagania: NFR-56 */
    @Test
    @Config(qualifiers = LANDSCAPE)
    fun keepsPictureUnderAreaPanel() {
        showMap()

        openAndClose(AreaButton)

        assertPictureStays()
    }

    /** Wiersz: karta V2 A-1 z boku po ustaleniu widoku się zamyka, a obraz mapy stoi. Wymagania: NFR-51, NFR-56 */
    @Test
    @Config(qualifiers = LANDSCAPE)
    fun keepsPictureWhenSideCardCloses() {
        showMap()
        change {
            focus = MapFocus.Building(symbol = "A-1")
            isCardBeside = true
        }
        camera.clear()

        change {
            focus = null
            isCardBeside = false
        }

        assertPictureStays()
    }

    /**
     * Wiersz: „Wstecz” przy karcie V2 A-1 z boku → zaznaczenie znika klatkę przed zjazdem karty, a obraz mapy stoi.
     * Wymagania: NFR-51, NFR-56
     */
    @Test
    @Config(qualifiers = LANDSCAPE)
    fun keepsPictureOnSideCardBack() {
        showMap()
        change {
            focus = MapFocus.Building(symbol = "A-1")
            isCardBeside = true
        }
        camera.clear()

        change { focus = null }
        change { isCardBeside = false }

        assertPictureStays()
    }

    /**
     * Wiersz: „Legenda” z boku otwiera się i zamyka, a granice kamery zostają te same, bo mapa nie zmienia
     * rozmiaru. Wymagania: NFR-39, NFR-51
     */
    @Test
    @Config(qualifiers = LANDSCAPE)
    fun keepsLimitsUnderLegend() {
        showMap()

        openAndClose(Legend)

        val changed = camera.limits.map { it.measures() }.filter { it != shown }
        assertTrue("Nowe granice kamery: $changed, były $shown", changed.isEmpty())
    }

    private fun openCard() {
        change {
            focus = MapFocus.Building(symbol = "A-1")
            cover = Card
        }
        camera.clear()
    }

    private fun openAndClose(button: SemanticsMatcher) {
        compose.onNode(button).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Zamknij").performClick()
        compose.waitForIdle()
    }

    private fun assertPictureStays() {
        val moved = camera.moves.filter { it.isVisible }
        assertTrue("Obraz mapy się ruszył: $moved", moved.isEmpty())
    }

    private fun change(block: () -> Unit) {
        compose.runOnIdle(block)
        compose.waitForIdle()
    }

    private fun showMap() {
        val model = testMapViewModel(pwrBuildings())
        compose.setContent {
            DostepnyKampusTheme {
                val state by model.uiState.collectAsState()
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    focus = focus,
                    contentPadding = PaddingValues(bottom = cover),
                    mapView = camera.view,
                    room = room,
                    content = sideCard.takeIf { isCardBeside },
                )
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }
        compose.waitForIdle()
        shown = camera.limits.lastOrNull().measures()
        camera.clear()
    }

    private fun MapLimits?.measures(): String = this?.let { "${it.bounds} ${it.widthDp}x${it.heightDp}" }.orEmpty()
}
