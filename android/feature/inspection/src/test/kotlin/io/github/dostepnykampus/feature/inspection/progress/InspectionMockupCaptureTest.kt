/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.inspection.progress

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.inspection.BuildingProgress
import io.github.dostepnykampus.core.model.inspection.InspectionCoverage
import io.github.dostepnykampus.core.model.inspection.InspectionMarker
import io.github.dostepnykampus.core.model.inspection.MarkerPlace
import io.github.dostepnykampus.core.model.inspection.ProgressMarker
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.util.TimeZone

/** Zrzuty postępu inwentaryzacji i znaczników Koordynatora. Wymagania: US11.1, US11.3, NFR-20 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class InspectionMockupCaptureTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val zone = TimeZone.getDefault()

    @Before
    fun warsaw() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Warsaw"))
    }

    @After
    fun restore() {
        TimeZone.setDefault(zone)
    }

    @Test
    fun capturesMarkersLight() = markers()

    @Test
    @Config(qualifiers = "+night")
    fun capturesMarkersDark() = markers()

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesMarkersLarge() = large { markers() }

    @Test
    fun capturesProgressLight() = ready(listOf(PENDING, COMPLETE))

    @Test
    @Config(qualifiers = "+night")
    fun capturesProgressDark() = ready(listOf(PENDING, COMPLETE))

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesProgressLarge() = large { ready(listOf(PENDING, COMPLETE)) }

    @Test
    fun capturesA1Light() = ready(listOf(FLOORS, PENDING))

    @Test
    @Config(qualifiers = "+night")
    fun capturesA1Dark() = ready(listOf(FLOORS, PENDING))

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesA1Large() = large { ready(listOf(FLOORS, PENDING)) }

    @Test
    fun capturesLoadingLight() = progress(ProgressUiState.Loading)

    @Test
    @Config(qualifiers = "+night")
    fun capturesLoadingDark() = progress(ProgressUiState.Loading)

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesLoadingLarge() = large { progress(ProgressUiState.Loading) }

    @Test
    fun capturesOfflineLight() = progress(ProgressUiState.Offline)

    @Test
    @Config(qualifiers = "+night")
    fun capturesOfflineDark() = progress(ProgressUiState.Offline)

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesOfflineLarge() = large { progress(ProgressUiState.Offline) }

    @Test
    fun capturesServerLight() = progress(ProgressUiState.ServerError)

    @Test
    @Config(qualifiers = "+night")
    fun capturesServerDark() = progress(ProgressUiState.ServerError)

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesServerLarge() = large { progress(ProgressUiState.ServerError) }

    @Test
    fun capturesForbiddenLight() = progress(ProgressUiState.Forbidden)

    @Test
    @Config(qualifiers = "+night")
    fun capturesForbiddenDark() = progress(ProgressUiState.Forbidden)

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesForbiddenLarge() = large { progress(ProgressUiState.Forbidden) }

    private fun large(draw: () -> Unit) {
        RuntimeEnvironment.setFontScale(2f)
        draw()
    }

    private fun capture(content: @Composable () -> Unit) {
        compose.setContent { DostepnyKampusTheme { content() } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private fun ready(buildings: List<BuildingProgress>) =
        progress(ProgressUiState.Ready(buildings = buildings, readAt = READ_AT, names = NAMES))

    private fun progress(state: ProgressUiState) =
        capture {
            ProgressContent(state = state, actions = ProgressActions(onBack = {}, onOpen = {}), onRefresh = {})
        }

    private fun markers() =
        capture {
            MarkersContent(
                state = MarkersUiState.Ready(
                    building = FLOORS,
                    asking = MARKER_ID,
                    floorLabels = mapOf("2" to "2 piętro"),
                ),
                actions = MarkerActions(onAsk = {}, onKeep = {}, onConfirm = {}, onRetry = {}),
                onBack = {},
            )
        }

    private companion object {
        const val MARKER_ID = "7f0c1c1e-0000-4000-8000-000000000001"
        val READ_AT: Instant = Instant.parse("2026-11-15T09:30:00Z")
        val FLOORS =
            BuildingProgress(
                buildingSymbol = "A-1",
                coverage = InspectionCoverage.Floors(floorsTotal = 5, floorsInspected = 4),
                pendingSubmissions = 3,
                acceptedSubmissions = 4,
                entrancesTotal = 6,
                entrancesCheckedOnSite = 1,
                markers =
                    listOf(
                        ProgressMarker(
                            marker =
                                InspectionMarker(
                                    id = MARKER_ID,
                                    buildingSymbol = "A-1",
                                    place = MarkerPlace.Floor(floorId = "2"),
                                    createdAt = Instant.parse("2026-11-12T10:00:00Z"),
                                    isRevoked = false,
                                    isMine = false,
                                ),
                            authorPseudonym = "Autor 14",
                        ),
                    ),
            )
        val COMPLETE =
            BuildingProgress(
                buildingSymbol = "C-18",
                coverage = InspectionCoverage.Whole(isInspected = true),
                pendingSubmissions = 0,
                acceptedSubmissions = 2,
                entrancesTotal = 2,
                entrancesCheckedOnSite = 2,
                markers = emptyList(),
            )
        val PENDING = COMPLETE.copy(
            buildingSymbol = "L-2",
            coverage = InspectionCoverage.Whole(isInspected = false),
            pendingSubmissions = 1,
            acceptedSubmissions = 0,
            entrancesCheckedOnSite = 0,
        )
        val NAMES = mapOf(
            "A-1" to "Gmach Główny",
            "C-18" to "Strefa Kultury Studenckiej",
            "L-2" to "Kompleks GEO-3EM",
        )

    }
}
