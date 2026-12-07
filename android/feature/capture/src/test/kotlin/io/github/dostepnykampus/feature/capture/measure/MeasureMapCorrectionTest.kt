/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

package io.github.dostepnykampus.feature.capture.measure

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.location.PositionAverage
import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Korekta punktu na mapie bez gestu, przyciskami mapy. Wymagania: US6.4, NFR-53 */
@RunWith(RobolectricTestRunner::class)
class MeasureMapCorrectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun movesPointOnMap() {
        val point = GeoPoint(longitude = 17.0, latitude = 51.0)
        val state =
            mutableStateOf(
                MeasureUiState.Finished(
                    PositionAverage(point = point, accuracyMeters = 5.0, fixCount = 4),
                    emptyMap(),
                    place = PlaceChoice.Outside,
                ),
            )
        compose.setContent {
            DostepnyKampusTheme {
                MeasureMapCorrection(state.value, JsonObject(emptyMap()), JsonObject(emptyMap())) { moved ->
                    state.value = state.value.copy(corrected = moved, floorId = null)
                }
            }
        }

        compose.onNodeWithText("Przesuń mapę, aby punkt stał na miejscu bariery.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Przesuń mapę w górę").performClick()
        compose.onNodeWithText("Korekta ręczna").assertIsDisplayed()
        assertTrue("Przycisk przesuwa punkt na północ", state.value.point.latitude > point.latitude)
        assertEquals("Długość geograficzna bez zmian", point.longitude, state.value.point.longitude, 1e-9)
    }

    @Test
    fun hidesMapOnFloorPlan() {
        val point = GeoPoint(longitude = 17.0, latitude = 51.0)
        val measured = PositionAverage(point = point, accuracyMeters = 5.0, fixCount = 4)
        val state = MeasureUiState.Finished(measured, emptyMap(), place = PlaceChoice.Outside).copy(floorId = "P1")
        compose.setContent {
            DostepnyKampusTheme { MeasureMapCorrection(state, JsonObject(emptyMap()), JsonObject(emptyMap())) {} }
        }

        val arrows = compose.onAllNodesWithContentDescription("Przesuń mapę w górę").fetchSemanticsNodes()
        assertEquals("Bez mapy przy wybranym piętrze", 0, arrows.size)
    }
}
