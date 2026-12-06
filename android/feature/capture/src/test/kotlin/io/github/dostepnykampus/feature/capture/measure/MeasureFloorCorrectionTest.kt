/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.location.PositionAverage
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.RoomList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Zmiana piętra i położenia bez gestu. Wymagania: US6.3, NFR-53 */
@RunWith(RobolectricTestRunner::class)
class MeasureFloorCorrectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun movesOnSelectedFloor() {
        val point = GeoPoint(longitude = 17.0, latitude = 51.0)
        val ring = listOf(point, point.copy(longitude = 17.001), point.copy(latitude = 51.001), point)
        val outline = GeoPolygon(listOf(ring))
        val building = Building(symbol = "A-1", name = null, outline = outline)
        val state =
            mutableStateOf(
                MeasureUiState.Finished(
                    PositionAverage(point = point, accuracyMeters = 5.0, fixCount = 4),
                    emptyMap(),
                    place = PlaceChoice.Chosen(building),
                ),
            )
        val plans =
            object : FloorPlans by NoMeasurePlans {
                override suspend fun floors(symbol: String) =
                    FloorList("PWr", listOf(Floor(id = "P1", label = "Pierwsze piętro", order = 1)))

                override suspend fun rooms(symbol: String, floor: String) = RoomList("PWr", outline, emptyList())
            }
        compose.setContent {
            DostepnyKampusTheme {
                MeasureFloorCorrection(state.value, plans) { symbol, floor, moved ->
                    assertEquals("Korekta pozostaje w wybranym budynku", building.symbol, symbol)
                    state.value = state.value.copy(floorId = floor, corrected = moved)
                }
            }
        }

        compose.onNodeWithText("Pierwsze piętro").performClick()
        compose.onNodeWithContentDescription("Przesuń mapę w prawo").performClick()
        compose.onNodeWithText("Korekta ręczna").assertIsDisplayed()
        assertEquals("Korekta pozostaje na wybranym piętrze", "P1", state.value.floorId)
        assertTrue("Przycisk przesuwa punkt na wschód", state.value.point.longitude > point.longitude)
    }
}

internal object NoMeasurePlans : FloorPlans {
    override suspend fun download(symbol: String): Boolean = false

    override suspend fun floors(symbol: String): FloorList? = null

    override suspend fun rooms(symbol: String, floor: String): RoomList? = null
}
