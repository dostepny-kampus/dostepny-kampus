/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.report.removed

import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.createBitmap
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.submission.own.SendState
import io.github.dostepnykampus.core.data.submission.sync.PendingPhotoDraft
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceDistance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.feature.capture.mine.MySubmissions
import io.github.dostepnykampus.feature.capture.mine.MySubmissionsActions
import io.github.dostepnykampus.feature.capture.mine.MySubmissionsContent
import io.github.dostepnykampus.feature.capture.mine.MySubmissionsUiState
import io.github.dostepnykampus.feature.capture.mine.OwnSubmissionItem
import io.github.dostepnykampus.feature.capture.photo.LocalPhotoDecodeContext
import io.github.dostepnykampus.feature.capture.photo.PhotoCamera
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Instant

/** Ekrany zgłoszenia usunięcia bariery. Wymagania: US8.4, BR-19, NFR-20 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class C7MockupCaptureTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun capturesEditingLight() = removed(RemovedStage.EDITING)

    @Test
    @Config(qualifiers = "+night")
    fun capturesEditingDark() = removed(RemovedStage.EDITING)

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesEditingLarge() = large { removed(RemovedStage.EDITING) }

    @Test
    fun capturesValidationLight() = removed(RemovedStage.EDITING, isPhotoMissing = true)

    @Test
    @Config(qualifiers = "+night")
    fun capturesValidationDark() = removed(RemovedStage.EDITING, isPhotoMissing = true)

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesValidationLarge() = large { removed(RemovedStage.EDITING, isPhotoMissing = true) }

    @Test
    fun capturesSaveFailedLight() = removed(RemovedStage.SAVE_FAILED)

    @Test
    @Config(qualifiers = "+night")
    fun capturesSaveFailedDark() = removed(RemovedStage.SAVE_FAILED)

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesSaveFailedLarge() = large { removed(RemovedStage.SAVE_FAILED) }

    @Test
    fun capturesOfflineLight() = offline()

    @Test
    @Config(qualifiers = "+night")
    fun capturesOfflineDark() = offline()

    @Test
    @Config(qualifiers = "w390dp-h1360dp-mdpi")
    fun capturesOfflineLarge() = large { offline() }

    private fun large(draw: () -> Unit) {
        RuntimeEnvironment.setFontScale(2f)
        draw()
    }

    private fun capture(content: @Composable () -> Unit) {
        compose.setContent { DostepnyKampusTheme { content() } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private fun removed(stage: RemovedStage, isPhotoMissing: Boolean = false) {
        val state =
            RemovedUiState(
                previous = LIFT,
                buildingName = "Gmach Główny",
                nearest = EntranceDistance(entrance = ENTRANCE, meters = 25.0),
                photo = if (stage == RemovedStage.SAVE_FAILED) photo() else null,
                isPhotoMissing = isPhotoMissing,
                stage = stage,
            )
        val actions = RemovedActions(camera = PhotoCamera(onTake = {}), onSend = {}, onBack = {})
        capture {
            CompositionLocalProvider(LocalPhotoDecodeContext provides Dispatchers.Unconfined) {
                RemovedContent(state = state, actions = actions)
            }
        }
    }

    private fun offline() {
        val item =
            OwnSubmissionItem(
                id = "removal",
                savedAt = Instant.parse("2026-10-30T09:30:00Z"),
                type = BarrierType.BROKEN_LIFT,
                buildingSymbol = "A-1",
                floorNumber = 1,
                state = SendState.LOCAL,
                refusal = null,
                isBarrierRemoved = true,
            )
        val state = MySubmissionsUiState.Ready(MySubmissions(listOf(item)), isOnline = false)
        val actions = MySubmissionsActions(onBack = {}, onMeasure = {}, onOpen = {}, onSync = {})
        capture { MySubmissionsContent(state = state, actions = actions, hasJustSaved = true) }
    }

    private fun photo(): PendingPhotoDraft {
        val file = File.createTempFile("podglad", ".png", compose.activity.cacheDir)
        val bitmap = createBitmap(width = 64, height = 48)
        try {
            bitmap.eraseColor(Color.GRAY)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bitmap.recycle()
        }
        return PendingPhotoDraft(photoId = "photo", path = file.absolutePath)
    }

    private companion object {
        val SITE = GeoPoint(longitude = 17.06209, latitude = 51.10785)
        val ENTRANCE =
            Entrance(
                id = "entrance",
                buildingSymbol = "A-1",
                name = "Wejście dostosowane",
                isMain = true,
                type = null,
                location = SITE,
                marking = EntranceMarking.ACCESSIBLE,
            )
        val LIFT =
            AcceptedBarrier(
                id = "tb9",
                location = SITE,
                severity = Severity.BLOCKING,
                type = BarrierType.BROKEN_LIFT,
                buildingSymbol = "A-1",
                verifiedAt = Instant.parse("2026-10-07T10:00:00Z"),
                floor = SubmissionFloor(number = 1),
            )
    }
}
