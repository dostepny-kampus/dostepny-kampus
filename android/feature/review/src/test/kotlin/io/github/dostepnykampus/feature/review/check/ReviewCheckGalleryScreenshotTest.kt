/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.check

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.building.AssessmentSource
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceAssessment
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.review.SimilarSubmission
import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.core.model.submission.SubmissionField
import io.github.dostepnykampus.core.model.submission.SubmissionKind
import io.github.dostepnykampus.core.model.submission.SubmissionStatus
import io.github.dostepnykampus.feature.review.queue.queued
import io.github.dostepnykampus.feature.review.queue.quick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Zrzuty R2 do galerii ekranów: stany sprawdzenia zgłoszenia. Wymagania: US10.1, US10.2, US10.3, NFR-17, NFR-20 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1800dp-xhdpi")
class ReviewCheckGalleryScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsBaseLight() = capture(ready())

    @Test
    @Config(qualifiers = "+night")
    fun drawsBaseDark() = capture(ready())

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsBaseFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ready())
    }

    @Test
    fun drawsOfflineLight() = capture(ready().copy(notice = CheckNotice.OFFLINE))

    @Test
    @Config(qualifiers = "+night")
    fun drawsOfflineDark() = capture(ready().copy(notice = CheckNotice.OFFLINE))

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsOfflineFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ready().copy(notice = CheckNotice.OFFLINE))
    }

    @Test
    fun drawsDuplicateLight() = capture(ready(), reason = "Duplikat")

    @Test
    @Config(qualifiers = "+night")
    fun drawsDuplicateDark() = capture(ready())

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsDuplicateFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ready(), reason = "Duplikat")
    }

    @Test
    fun drawsLoadingLight() = capture(ready().copy(photoUrls = listOf("a/p-a")))

    @Test
    @Config(qualifiers = "+night")
    fun drawsLoadingDark() = capture(ready().copy(photoUrls = listOf("a/p-a")))

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsLoadingFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ready().copy(photoUrls = listOf("a/p-a")))
    }

    @Test
    fun drawsChangedLight() = capture(changed())

    @Test
    @Config(qualifiers = "+night")
    fun drawsChangedDark() = capture(changed())

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsChangedFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(changed())
    }

    @Test
    fun drawsQuickLight() = capture(ready(quick(id = "a")))

    @Test
    @Config(qualifiers = "+night")
    fun drawsQuickDark() = capture(ready(quick(id = "a")))

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsQuickFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ready(quick(id = "a")))
    }

    @Test
    fun drawsRemovedLight() = capture(removed())

    @Test
    @Config(qualifiers = "+night")
    fun drawsRemovedDark() = capture(removed())

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsRemovedFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(removed())
    }

    @Test
    fun drawsRejectInvalidLight() = capture(ready().copy(notice = CheckNotice.REASON_MISSING))

    @Test
    @Config(qualifiers = "+night")
    fun drawsRejectInvalidDark() = capture(ready().copy(notice = CheckNotice.REASON_MISSING))

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsRejectInvalidFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ready().copy(notice = CheckNotice.REASON_MISSING))
    }

    @Test
    fun drawsAcceptInvalidLight() = capture(ready(quick(id = "a")).copy(notice = CheckNotice.TYPE_MISSING))

    @Test
    @Config(qualifiers = "+night")
    fun drawsAcceptInvalidDark() = capture(ready(quick(id = "a")).copy(notice = CheckNotice.TYPE_MISSING))

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsAcceptInvalidFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ready(quick(id = "a")).copy(notice = CheckNotice.TYPE_MISSING))
    }

    @Test
    fun drawsEntranceLight() = capture(entrance())

    @Test
    @Config(qualifiers = "+night")
    fun drawsEntranceDark() = capture(entrance())

    @Test
    @Config(qualifiers = "w360dp-h3600dp-xhdpi")
    fun drawsEntranceFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(entrance())
    }

    private fun capture(state: CheckUiState.Ready, reason: String? = null) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DostepnyKampusTheme {
                ReviewCheckContent(
                    state = state,
                    actions = ReviewCheckActions(onBack = {}, onDecided = {}, onCover = { _, _ -> }),
                    decision = DecisionActions(onAccept = {}, onReject = {}),
                    onRetry = {},
                )
            }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        reason?.let { compose.onNodeWithText(it).performSemanticsAction(SemanticsActions.OnClick) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        repeat(FRAMES) { compose.mainClock.advanceTimeByFrame() }
        shadowOf(Looper.getMainLooper()).idle()
        compose.onRoot().captureToImage()
        compose.onRoot().captureRoboImage()
    }

    private fun ready(submission: Submission = CHECKED): CheckUiState.Ready =
        CheckUiState.Ready(
            submission = submission,
            photoUrls = emptyList(),
            similar = listOf(SimilarSubmission(NEAR, 4.0), SimilarSubmission(FAR, 8.0)),
        )

    private fun changed(): CheckUiState.Ready =
        ready().copy(notice = CheckNotice.CHANGED, changed = listOf(SubmissionField.SEVERITY))

    private fun removed(): CheckUiState.Ready {
        val gone = CHECKED.run { copy(content = content.copy(isBarrierRemoved = true, replacesSubmissionId = "p")) }
        return ready(gone).copy(
            photoUrls = listOf("a/p-a"),
            previous = PreviousSubmission(status = SubmissionStatus.ARCHIVED, photoUrl = "p/p-p"),
        )
    }

    private fun entrance(): CheckUiState.Ready {
        val change =
            CHECKED.content.copy(
                kind = SubmissionKind.ENTRANCE_MARKING,
                entranceId = ENTRANCE.id,
                entranceMarking = EntranceMarking.ACCESSIBLE,
            )
        val assessed = EntranceAssessment(date = LocalDate.of(2023, 12, 18), source = AssessmentSource.IMPORT)
        val current = CurrentMarking(entrance = ENTRANCE.copy(assessment = assessed), isChangedSinceSent = false)
        return ready(CHECKED.copy(content = change)).copy(current = current, similar = emptyList())
    }

    private companion object {
        const val SETTLE_MS = 1_000L
        const val FRAMES = 5
        val CHECKED = queued(id = "a", day = 27)
        val NEAR = queued(id = "b", day = 20).copy(status = SubmissionStatus.ACCEPTED)
        val FAR = queued(id = "c", day = 18).copy(status = SubmissionStatus.ACCEPTED)
        val ENTRANCE =
            Entrance(
                id = "n/1",
                buildingSymbol = "C-13",
                name = "Wejście A",
                isMain = false,
                type = null,
                location = CHECKED.content.location,
                marking = EntranceMarking.INACCESSIBLE,
            )
    }
}
