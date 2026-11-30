/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.barrier

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.feature.map.PHOTO_URL
import io.github.dostepnykampus.feature.map.overlay.SheetExits
import io.github.dostepnykampus.feature.map.photoAvailable
import io.github.dostepnykampus.feature.map.usePhotoLoader
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/** Arkusz bariery na V1 po dotknięciu znaku. Wymagania: US1.5, NFR-21, NFR-53 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class BarrierSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()

    /**
     * Wiersz: arkusz bariery, typ, uciążliwość, miejsce, data sprawdzenia, zdjęcie z opisem, „Zamknij” i wiersz
     *   budynku zamiast „Pokaż opis budynku” (PW-5).
     * Scenariusz: przegladanie-mapy.feature: Dotknięcie znaku bariery pokazuje jej opis z miejscem
     *
     * Wymagania: US1.5, US2.8, NFR-18
     */
    @Test
    fun showsBarrierInBuilding() {
        usePhotoLoader(compose.activity, photoAvailable())
        val chosen = inBuilding()
        compose.setContent { Sheet(chosen.copy(barrier = chosen.barrier.copy(photoUrl = PHOTO_URL))) }

        val place = "A-1 Gmach Główny · Wejście Cesarskie, parter"
        val texts = listOf("Blokada", "Schody przy wejściu", place, "Sprawdzone 14.10.2026")
        texts.forEach { compose.onNodeWithText(it).assertExists() }
        compose.waitUntil(WAIT_MS) { photoShown() }
        compose.onNodeWithContentDescription("Zdjęcie bariery: Schody przy wejściu").assertExists()
        compose.onNodeWithText("Zamknij").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithContentDescription("Budynek A-1").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("Pokaż opis budynku").assertDoesNotExist()
        assertEquals(listOf("zamknij", "A-1"), clicks)
    }

    /** Wiersz: bariera poza budynkiem ma „Poza budynkiem” i nie ma wiersza budynku. Wymagania: US1.5, BR-G2 */
    @Test
    fun showsBarrierOutside() {
        val barrier = barrier(type = null, symbol = null, floor = null).copy(verifiedAt = null)
        compose.setContent { Sheet(ChosenBarrier(barrier = barrier, building = null, entrance = null)) }

        listOf("Bariera", "Poza budynkiem").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onNodeWithContentDescription("Budynek", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Sprawdzone", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Na ścieżce dostosowanej.").assertDoesNotExist()
    }

    /**
     * Wiersz: bariera na odcinku ścieżki dostosowanej ma pod miejscem „Na ścieżce dostosowanej.”.
     * Scenariusz (częściowo): przegladanie-mapy.feature: Odcinek ścieżki z przyjętą blokadą wygląda inaczej, a arkusz
     *   bariery mówi o ścieżce
     *
     * Wymagania: US1.4, NFR-19
     */
    @Test
    fun tellsBarrierIsOnPath() {
        val barrier = barrier(type = BarrierType.OBSTACLE_IN_PASSAGE, symbol = null, floor = null)
        val chosen = ChosenBarrier(barrier = barrier, building = null, entrance = null, isOnPath = true)
        compose.setContent { Sheet(chosen) }

        listOf("Poza budynkiem", "Na ścieżce dostosowanej.").forEach { compose.onNodeWithText(it).assertExists() }
    }

    /** Wiersz: przy czcionce 200% arkusz się przewija, a wiersz budynku stoi pod nagłówkiem. Wymagania: NFR-20 */
    @Test
    @Config(fontScale = 2f)
    fun matchesLargeFontMockup() {
        compose.setContent { Sheet(inBuilding()) }

        compose.onNodeWithContentDescription("Budynek A-1").performScrollTo().assertExists()
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut do porównania z makietą hi-fi „m-v1-mapa-bariera”, motyw jasny. */
    @Test
    fun matchesLightMockup() {
        compose.setContent { Sheet(inBuilding()) }
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut do porównania z makietą hi-fi „m-v1-mapa-bariera”, motyw ciemny. */
    @Test
    @Config(qualifiers = "+night")
    fun matchesDarkMockup() {
        compose.setContent { Sheet(inBuilding()) }
        compose.onRoot().captureRoboImage()
    }

    @Composable
    private fun Sheet(chosen: ChosenBarrier) {
        DostepnyKampusTheme {
            Box(Modifier.fillMaxSize().background(MapGround)) {
                BarrierSheet(
                    chosen = chosen,
                    exits = SheetExits(onClose = { clicks += "zamknij" }, onBuilding = { clicks += it }),
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }

    private fun photoShown() =
        compose
            .onAllNodesWithContentDescription("Zdjęcie bariery: Schody przy wejściu")
            .fetchSemanticsNodes()
            .isNotEmpty()

    private fun inBuilding(): ChosenBarrier {
        val ground = SubmissionFloor(number = 0)
        val barrier = barrier(type = BarrierType.STAIRS_AT_ENTRANCE, symbol = "A-1", floor = ground)
        val building = Building(symbol = "A-1", name = "Gmach Główny", outline = OUTLINE)
        return ChosenBarrier(barrier = barrier, building = building, entrance = "Wejście Cesarskie")
    }

    private fun barrier(type: BarrierType?, symbol: String?, floor: SubmissionFloor?) =
        AcceptedBarrier(
            id = "z1",
            location = GeoPoint(longitude = 17.06, latitude = 51.107),
            severity = Severity.BLOCKING,
            type = type,
            buildingSymbol = symbol,
            verifiedAt = Instant.parse("2026-10-14T10:00:00Z"),
            floor = floor,
        )

    private companion object {
        const val WAIT_MS = 5_000L
        val MapGround = Color(0xFFBEE3F2)
        val CORNERS = listOf(0.0 to 0.0, 1.0 to 0.0, 1.0 to 1.0, 0.0 to 0.0)
        val OUTLINE = GeoPolygon(listOf(CORNERS.map { (lon, lat) -> GeoPoint(longitude = lon, latitude = lat) }))
    }
}
