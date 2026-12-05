/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.layout.SideSheetWidth
import io.github.dostepnykampus.core.map.camera.shiftedEast
import io.github.dostepnykampus.core.map.camera.shiftedNorth
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.feature.map.CampusMapScreen
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.testMapViewModel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val Card = 280.dp

private val Short = 411.dp

private val Long = 891.dp

/**
 * Obrót telefonu przy otwartej karcie budynku A-1: mapa zmienia okno, a karta od dołu przechodzi na bok i z powrotem.
 * Po ustaleniu się karty budynek stoi w części mapy odkrytej spod karty i paska.
 *
 * Wymagania: N7, US2.8, NFR-22, NFR-56
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w891dp-h891dp-xhdpi")
class CardRotationCameraTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val camera = RecordedCamera()
    private val model = testMapViewModel(pwrBuildings())
    private var isWide by mutableStateOf(false)
    private var cover by mutableStateOf(0.dp)
    private var isCardBeside by mutableStateOf(false)
    private val sideCard: @Composable () -> Unit = { Box(Modifier.fillMaxHeight().width(SideSheetWidth)) }

    /** Wiersz: karta A-1 od dołu, obrót do poziomu, karta z boku: A-1 obok karty. */
    @Test
    fun besideCardAfterTurningSideways() {
        showCard()

        turn(isSideways = true)

        assertBuildingInFreeMap()
    }

    /** Wiersz: karta A-1 od dołu, obrót do poziomu i z powrotem do pionu: A-1 nad kartą. */
    @Test
    fun aboveCardAfterTurningBack() {
        showCard()
        turn(isSideways = true)

        turn(isSideways = false)

        assertBuildingInFreeMap()
    }

    private fun turn(isSideways: Boolean) {
        compose.runOnIdle {
            isWide = isSideways
            isCardBeside = isSideways
            cover = if (isSideways) 0.dp else Card
        }
        compose.waitForIdle()
    }

    private fun assertBuildingInFreeMap() {
        val data = checkNotNull(model.uiState.value.mapData)
        val outline = checkNotNull(data.outlinesBySymbol["A-1"])
        val picture = checkNotNull(camera.picture)
        val edges = camera.edges
        val focus = edges.focusOf(picture)
        val width = (if (isWide) Long else Short).value - edges.endDp
        val height = (if (isWide) Short else Long).value - edges.topDp - edges.bottomDp
        val west = focus.shiftedEast(-width / 2).center.longitude
        val east = focus.shiftedEast(width / 2).center.longitude
        val south = focus.shiftedNorth(-height / 2).center.latitude
        val north = focus.shiftedNorth(height / 2).center.latitude
        val free = CampusBounds(west = west, south = south, east = east, north = north)
        val middle = outline.middle()
        assertTrue(
            "A-1 ($middle) poza wolną częścią mapy $free, kamera $picture",
            middle.first in west..east && middle.second in south..north,
        )
    }

    private fun CampusBounds.middle(): Pair<Double, Double> = (west + east) / 2 to (south + north) / 2

    private fun showCard() {
        compose.setContent {
            DostepnyKampusTheme {
                val state by model.uiState.collectAsState()
                val size: Pair<Dp, Dp> = if (isWide) Long to Short else Short to Long
                Box(Modifier.requiredSize(width = size.first, height = size.second)) {
                    CampusMapScreen(
                        state = state,
                        onListChange = {},
                        onSearch = {},
                        onBuildingClick = {},
                        focus = MapFocus.Building(symbol = "A-1"),
                        contentPadding = PaddingValues(bottom = cover),
                        mapView = camera.view,
                        content = sideCard.takeIf { isCardBeside },
                    )
                }
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }
        compose.runOnIdle { cover = Card }
        compose.waitForIdle()
    }
}
