/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.location.PositionAverage
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.RoomList
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Przełącznik „Plan piętra” i „Mapa” w budynku szczegółowym. Wymagania: US6.3, US6.4, NFR-21, NFR-22, NFR-53 */
@RunWith(RobolectricTestRunner::class)
class MeasureCorrectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val state = mutableStateOf(finished(PlaceChoice.Chosen(A1)))

    @Test
    fun opensPlanFirst() {
        show(DETAILED)

        compose.onNodeWithText("Plan piętra").assertIsSelected()
        compose.onNodeWithText("Mapa").assertIsNotSelected()
        compose.onNodeWithText("Pierwsze piętro").assertIsDisplayed()
        assertEquals("Bez mapy przy planie", 0, mapNodes())
    }

    @Test
    fun keepsPointAndFloorOnMap() {
        show(DETAILED)
        compose.onNodeWithText("Pierwsze piętro").performClick()
        compose.onNodeWithContentDescription("Przesuń mapę w prawo").performClick()
        val onPlan = state.value.point

        compose.onNodeWithText("Mapa").performClick()
        compose.onNodeWithText("Mapa").assertIsSelected()
        val floors = compose.onAllNodesWithText("Pierwsze piętro").fetchSemanticsNodes()
        assertEquals("Bez wyboru piętra przy mapie", 0, floors.size)
        compose.onNodeWithContentDescription(MAP).assertIsDisplayed()
        compose.onNodeWithContentDescription("Przesuń mapę w górę").performClick()

        assertEquals("Mapa zostawia wybrane piętro", "P1", state.value.floorId)
        assertTrue("Mapa przesuwa punkt z planu na północ", state.value.point.latitude > onPlan.latitude)
        assertEquals("Długość z planu zostaje", onPlan.longitude, state.value.point.longitude, DELTA)
    }

    @Test
    fun showsOnlyMapInBasicBuilding() {
        show(NoMeasurePlans)

        compose.onNodeWithContentDescription(MAP).assertIsDisplayed()
        assertEquals("Bez przełącznika", 0, compose.onAllNodesWithText("Plan piętra").fetchSemanticsNodes().size)
    }

    /** W oknie 800 × 360 dp mapa ma najwyżej 216 dp, a przyciski mapy mieszczą się na niej. Wymagania: N5, N4 */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun fitsMapInShortWindow() {
        show(DETAILED)
        compose.onNodeWithText("Mapa").performClick()

        assertFits(compose.onNodeWithContentDescription(MAP))
    }

    /** W oknie 800 × 360 dp plan ma tę samą wysokość co mapa. Wymagania: N5, N4 */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun fitsPlanInShortWindow() {
        show(DETAILED)
        compose.onNodeWithText("Pierwsze piętro").performClick()

        assertFits(compose.onNodeWithContentDescription("Przesuń mapę, aby punkt stał na miejscu bariery."))
    }

    private fun assertFits(surface: SemanticsNodeInteraction) {
        val frame = surface.getBoundsInRoot()
        val height = frame.bottom - frame.top
        assertTrue("Powierzchnia ma $height, najwyżej 216 dp", height.value <= SHORT_LIMIT + DELTA)
        val zoomIn = compose.onNodeWithContentDescription("Powiększ").getBoundsInRoot()
        val zoomOut = compose.onNodeWithContentDescription("Pomniejsz").getBoundsInRoot()
        assertTrue("„Powiększ” na mapie", inside(zoomIn, frame))
        assertTrue("„Pomniejsz” na mapie", inside(zoomOut, frame))
        assertTrue("„Powiększ” w górnym rzędzie", zoomIn.top - frame.top < TARGET)
        assertTrue("„Powiększ” w prawej kolumnie", frame.right - zoomIn.right < TARGET)
        assertTrue("„Pomniejsz” pod „Powiększ”", zoomOut.top >= zoomIn.bottom && zoomOut.right == zoomIn.right)
    }

    private fun inside(button: DpRect, frame: DpRect) =
        button.left >= frame.left &&
            button.right <= frame.right &&
            button.top >= frame.top &&
            button.bottom <= frame.bottom

    private fun mapNodes() = compose.onAllNodesWithContentDescription(MAP).fetchSemanticsNodes().size

    private fun show(plans: FloorPlans) {
        compose.setContent {
            DostepnyKampusTheme {
                MeasureCorrection(
                    state = state.value,
                    plans = plans,
                    onCorrection = { _, floor, moved ->
                        state.value = state.value.copy(floorId = floor, corrected = moved ?: state.value.corrected)
                    },
                ) {
                    MeasureMapCorrection(state.value, JsonObject(emptyMap())) {
                        state.value = state.value.copy(corrected = it)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private companion object {
        const val DELTA = 1e-3
        const val SHORT_LIMIT = 216f
        val TARGET = 48.dp
        const val MAP = "Mapa kampusu PWr z punktem bariery na środku. Przesuń mapę, aby punkt stał na miejscu bariery."
        val POINT = GeoPoint(longitude = 17.0, latitude = 51.0)
        val OUTLINE =
            GeoPolygon(listOf(listOf(POINT, POINT.copy(longitude = 17.001), POINT.copy(latitude = 51.001), POINT)))
        val A1 = Building(symbol = "A-1", name = null, outline = OUTLINE)
        val DETAILED =
            object : FloorPlans by NoMeasurePlans {
                override suspend fun floors(symbol: String) =
                    FloorList("PWr", listOf(Floor(id = "P1", label = "Pierwsze piętro", order = 1)))

                override suspend fun rooms(symbol: String, floor: String) = RoomList("PWr", OUTLINE, emptyList())
            }

        fun finished(place: PlaceChoice) =
            MeasureUiState.Finished(
                PositionAverage(POINT, accuracyMeters = 5.0, fixCount = 4),
                emptyMap(),
                place = place,
            )
    }
}
