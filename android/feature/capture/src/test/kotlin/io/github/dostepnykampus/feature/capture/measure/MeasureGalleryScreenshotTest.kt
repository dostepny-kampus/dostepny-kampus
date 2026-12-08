/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.geo.building.BuildingHint
import io.github.dostepnykampus.core.location.GnssSystem
import io.github.dostepnykampus.core.location.PositionAverage
import io.github.dostepnykampus.core.location.Satellite
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.capture.location.LocationPermissionContent
import io.github.dostepnykampus.feature.capture.location.LocationPermissionState
import kotlinx.serialization.json.JsonObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/** Zrzuty wzorcowe stanów C1 do galerii: motyw jasny, ciemny, czcionka 200%. Wymagania: US6.1, US6.2, NFR-17 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h850dp-xhdpi")
class MeasureGalleryScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsSearchingLight() = capture(Scene.Searching)

    @Test
    @Config(qualifiers = "+night")
    fun drawsSearchingDark() = capture(Scene.Searching)

    @Test
    @Config(fontScale = 2f)
    fun drawsSearchingFont200() = capture(Scene.Searching)

    @Test
    fun drawsMeasuringLight() = capture(Scene.Measuring)

    @Test
    @Config(qualifiers = "+night")
    fun drawsMeasuringDark() = capture(Scene.Measuring)

    @Test
    @Config(fontScale = 2f)
    fun drawsMeasuringFont200() = capture(Scene.Measuring)

    @Test
    fun drawsSuggestedLight() = capture(Scene.Suggested)

    @Test
    @Config(qualifiers = "+night")
    fun drawsSuggestedDark() = capture(Scene.Suggested)

    @Test
    @Config(fontScale = 2f)
    fun drawsSuggestedFont200() = capture(Scene.Suggested)

    @Test
    fun drawsChosenLight() = capture(Scene.Chosen)

    @Test
    @Config(qualifiers = "+night")
    fun drawsChosenDark() = capture(Scene.Chosen)

    @Test
    @Config(fontScale = 2f)
    fun drawsChosenFont200() = capture(Scene.Chosen)

    @Test
    fun drawsOutsideLight() = capture(Scene.Outside)

    @Test
    @Config(qualifiers = "+night")
    fun drawsOutsideDark() = capture(Scene.Outside)

    @Test
    @Config(fontScale = 2f)
    fun drawsOutsideFont200() = capture(Scene.Outside)

    @Test
    fun drawsPickingLight() = capture(Scene.Picking)

    @Test
    @Config(qualifiers = "+night")
    fun drawsPickingDark() = capture(Scene.Picking)

    @Test
    @Config(fontScale = 2f)
    fun drawsPickingFont200() = capture(Scene.Picking)

    @Test
    fun drawsNoConsentLight() = capture(Scene.NoConsent)

    @Test
    @Config(qualifiers = "+night")
    fun drawsNoConsentDark() = capture(Scene.NoConsent)

    @Test
    @Config(fontScale = 2f)
    fun drawsNoConsentFont200() = capture(Scene.NoConsent)

    @Test
    @Config(qualifiers = TALL)
    fun drawsCorrectionLight() = capture(Scene.Correction)

    @Test
    @Config(qualifiers = "w390dp-h1400dp-night-xhdpi")
    fun drawsCorrectionDark() = capture(Scene.Correction)

    @Test
    @Config(qualifiers = TALL, fontScale = 2f)
    fun drawsCorrectionFont200() = capture(Scene.Correction)

    private enum class Scene { Searching, Measuring, Suggested, Chosen, Outside, Picking, NoConsent, Correction }

    private fun capture(scene: Scene) {
        compose.setContent {
            DostepnyKampusTheme {
                if (scene == Scene.NoConsent) {
                    LocationPermissionContent(
                        state = LocationPermissionState.MISSING,
                        onAllow = {},
                        onOpenSettings = {},
                        onBack = {},
                    )
                } else {
                    MeasureContent(
                        state = state(scene),
                        onRepeat = {},
                        onBack = {},
                        buildings = NEAREST,
                        connection = if (scene == Scene.Outside) OFFLINE else MeasureConnection(),
                        floorCorrection = { finished ->
                            if (scene == Scene.Correction) {
                                MeasureCorrection(finished, PLANS, onCorrection = { _, _, _ -> }) {
                                    MeasureMapCorrection(finished, JsonObject(emptyMap()), JsonObject(emptyMap())) {}
                                }
                            }
                        },
                    )
                }
            }
        }
        if (scene == Scene.Picking) compose.onNodeWithText("Wybierz inny").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private fun state(scene: Scene): MeasureUiState =
        when (scene) {
            Scene.Searching -> MeasureUiState.Searching
            Scene.Measuring -> measuring()
            Scene.Suggested, Scene.Picking -> finished(PlaceChoice.Suggested(NEAREST.items.first()))
            Scene.Chosen -> finished(PlaceChoice.Chosen(A6))
            Scene.Outside, Scene.NoConsent -> finished(PlaceChoice.Outside)
            Scene.Correction -> corrected()
        }

    private fun corrected() = finished(PlaceChoice.Chosen(A1)).copy(floorId = "A-1/p2", corrected = AVERAGE.point)

    private fun measuring() =
        MeasureUiState.Measuring(remainingSeconds = REMAINING, average = AVERAGE, satellites = SATELLITES, sky = SKY)

    private fun finished(place: PlaceChoice) =
        MeasureUiState.Finished(average = AVERAGE, satellites = SATELLITES, sky = SKY, place = place)

    private companion object {
        const val REMAINING = 12
        const val STEP = 4e-5
        const val SOURCE = "Politechnika Wrocławska"
        const val TALL = "w390dp-h1400dp-xhdpi"
        val AVERAGE = PositionAverage(GeoPoint(longitude = 17.06, latitude = 51.11), 0.8, fixCount = 30)
        val SATELLITES = mapOf(GnssSystem.GPS to 7, GnssSystem.GALILEO to 5, GnssSystem.GLONASS to 4)
        val SKY =
            listOf(
                Satellite(
                    system = GnssSystem.GPS,
                    id = 1,
                    azimuthDegrees = 20.0,
                    elevationDegrees = 60.0,
                    isUsedInFix = true,
                ),
                Satellite(
                    system = GnssSystem.GPS,
                    id = 2,
                    azimuthDegrees = 110.0,
                    elevationDegrees = 30.0,
                    isUsedInFix = true,
                ),
                Satellite(
                    system = GnssSystem.GALILEO,
                    id = 3,
                    azimuthDegrees = 200.0,
                    elevationDegrees = 45.0,
                    isUsedInFix = true,
                ),
                Satellite(
                    system = GnssSystem.GLONASS,
                    id = 4,
                    azimuthDegrees = 300.0,
                    elevationDegrees = 15.0,
                    isUsedInFix = true,
                ),
            )
        val A1 = building(symbol = "A-1", name = "Gmach Główny")
        val A6 = building(symbol = "A-6", name = "Karlicówka")
        val A7 = building(symbol = "A-7", name = null)
        val NEAREST =
            Buildings(
                listOf(
                    BuildingHint(A1, distanceMeters = 2.0, isInside = false),
                    BuildingHint(A6, distanceMeters = 22.0, isInside = false),
                    BuildingHint(A7, distanceMeters = 31.0, isInside = false),
                ),
            )
        val OFFLINE = MeasureConnection(isOnline = false, lastSyncedAt = Instant.parse("2026-10-29T15:20:00Z"))

        val PLAN_CORNER = GeoPoint(longitude = 17.06 - 4.5 * STEP, latitude = 51.11 - 2 * STEP)
        val ROOMS =
            listOf(
                room("101", RoomCategory.LECTURE_HALL, rectangle(east = 0.0..2.5, north = 0.0..4.0)),
                room(null, RoomCategory.CORRIDOR, rectangle(east = 2.5..6.0, north = 1.5..2.5)),
                room("102", RoomCategory.CLASSROOM, rectangle(east = 2.5..6.0, north = 2.5..4.0)),
                room("103", RoomCategory.CLASSROOM, rectangle(east = 2.5..6.0, north = 0.0..1.5)),
            )
        val PLANS =
            object : FloorPlans by NoMeasurePlans {
                override suspend fun floors(symbol: String) =
                    FloorList(
                        source = SOURCE,
                        floors = listOf(1, 2, 3).map { Floor(id = "A-1/p$it", label = "$it piętro", order = it) },
                    )

                override suspend fun rooms(symbol: String, floor: String) =
                    RoomList(
                        source = SOURCE,
                        floorOutline = rectangle(east = 0.0..6.0, north = 0.0..4.0),
                        rooms = ROOMS,
                    )
            }

        fun rectangle(east: ClosedRange<Double>, north: ClosedRange<Double>): GeoPolygon {
            val corners =
                listOf(
                    east.start to north.start,
                    east.endInclusive to north.start,
                    east.endInclusive to north.endInclusive,
                    east.start to north.endInclusive,
                ).map { (x, y) ->
                    GeoPoint(longitude = PLAN_CORNER.longitude + x * STEP, latitude = PLAN_CORNER.latitude + y * STEP)
                }
            return GeoPolygon(listOf(corners))
        }

        fun room(number: String?, category: RoomCategory, area: GeoPolygon) =
            Room(
                id = number ?: "korytarz",
                number = number,
                function = category.name,
                category = category,
                geometry = area,
                labelPoint =
                    area.rings.first().run {
                        GeoPoint(longitude = map { it.longitude }.average(), latitude = map { it.latitude }.average())
                    },
                isLabelled = number != null,
            )

        fun building(symbol: String, name: String?) =
            Building(
                symbol = symbol,
                name = name,
                outline = GeoPolygon(listOf(List(4) { GeoPoint(longitude = 17.06, latitude = 51.11) })),
            )
    }
}
