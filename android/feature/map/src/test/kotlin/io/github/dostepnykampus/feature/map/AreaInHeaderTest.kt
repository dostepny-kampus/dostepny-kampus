/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.camera.RecordedCamera
import io.github.dostepnykampus.feature.map.camera.pwrBuildings
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.room.RoomCard
import io.github.dostepnykampus.feature.map.room.RoomCardFixtures
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val AREA = "Teren: Kampus główny. Zmień teren"

/**
 * Przycisk terenu w niskim oknie w widoku mapy z danymi PWr: stoi na początku wiersza nagłówka przed polem,
 * gdy wiersz go mieści, a przy czcionce 200% zostaje na mapie. Jest najwyżej jeden, a przy otwartej karcie sali
 * nie ma go wcale.
 *
 * Wymagania: N2, N4, US1.6, US1.7, NFR-19, NFR-20
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-xhdpi")
class AreaInHeaderTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Wiersz: okno 800 × 360 dp → przycisk terenu przed polem w wierszu nagłówka, pole i „Pokaż listę” za nim. */
    @Test
    fun putsAreaBeforeField() {
        show()

        val area = areaBounds()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        val toggle = compose.onNodeWithText("Pokaż listę").getBoundsInRoot()
        assertTrue("teren przed polem: $area, $field", area.right <= field.left)
        assertTrue("w jednym wierszu: $area, $field", area.top < field.bottom && area.bottom > field.top)
        assertTrue("pole przed „Pokaż listę”: $field, $toggle", field.right <= toggle.left)
    }

    /** Wiersz: okno 800 × 360 dp i czcionka 200% → wiersz nie mieści przycisku, więc stoi on na mapie pod polem. */
    @Test
    @Config(fontScale = 2f)
    fun keepsAreaOnMapWithLargeFont() {
        show()

        val area = areaBounds()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        assertTrue("teren pod nagłówkiem: $area, $field", area.top >= field.bottom)
    }

    /** Wiersz: okno 360 × 800 dp → przycisk terenu na mapie pod polem, jak dotąd. */
    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun keepsAreaOnMapInTallWindow() {
        show()

        val area = areaBounds()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        assertTrue("teren pod polem: $area, $field", area.top >= field.bottom)
    }

    /**
     * Wiersz: okno 800 × 360 dp, przycisk terenu w nagłówku, potem karta sali → przycisku terenu nie ma ani
     * w nagłówku, ani na mapie; po zamknięciu karty wraca do nagłówka.
     */
    @Test
    fun hidesAreaWhileRoomCardOpenInLowWindow() {
        val room = showWithRoom()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        assertTrue("teren najpierw w nagłówku: ${areaBounds()}, $field", areaBounds().top < field.bottom)

        room.value = openRoom()
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription(AREA).assertCountEquals(0)

        room.value = null
        compose.waitForIdle()
        val back = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        assertTrue("teren znów w nagłówku: ${areaBounds()}, $back", areaBounds().top < back.bottom)
    }

    /** Wiersz: okno 360 × 800 dp, karta sali → przycisku terenu nie ma na mapie; po zamknięciu karty wraca. */
    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun hidesAreaWhileRoomCardOpenInTallWindow() {
        val room = showWithRoom()
        areaBounds()

        room.value = openRoom()
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription(AREA).assertCountEquals(0)

        room.value = null
        compose.waitForIdle()
        areaBounds()
    }

    private fun openRoom(): OpenRoom =
        OpenRoom(card = RoomCard(found = RoomCardFixtures.FOUND, way = null), onClose = {}, onStep = {})

    private fun showWithRoom(): MutableState<OpenRoom?> {
        val model = testMapViewModel(pwrBuildings())
        val room = mutableStateOf<OpenRoom?>(null)
        compose.setContent {
            DostepnyKampusTheme {
                val state by model.uiState.collectAsState()
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    mapView = RecordedCamera().view,
                    room = room.value,
                )
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }
        compose.waitForIdle()
        return room
    }

    private fun areaBounds(): DpRect {
        compose.onAllNodesWithContentDescription(AREA).assertCountEquals(1)
        return compose.onNode(hasContentDescription(AREA)).getBoundsInRoot()
    }

    private fun show() {
        val model = testMapViewModel(pwrBuildings())
        compose.setContent {
            DostepnyKampusTheme {
                CampusMapScreen(
                    onBuildingClick = {},
                    focus = null,
                    contentPadding = PaddingValues(bottom = 0.dp),
                    mapView = RecordedCamera().view,
                    viewModel = model,
                )
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }
        compose.waitForIdle()
        val toMap = compose.onAllNodesWithText("Pokaż mapę").fetchSemanticsNodes()
        if (toMap.isNotEmpty()) {
            compose.onNodeWithText("Pokaż mapę").performClick()
            compose.waitForIdle()
        }
    }
}
