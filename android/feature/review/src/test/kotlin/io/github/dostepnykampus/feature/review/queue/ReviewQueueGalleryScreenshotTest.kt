/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Zrzuty R1 do galerii ekranów: stany listy bez zgłoszeń. Wymagania: US10.4, NFR-17, NFR-50 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1800dp-xhdpi")
class ReviewQueueGalleryScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsOfflineLight() = capture(ReviewQueueUiState.Offline)

    @Test
    @Config(qualifiers = "+night")
    fun drawsOfflineDark() = capture(ReviewQueueUiState.Offline)

    @Test
    fun drawsOfflineFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ReviewQueueUiState.Offline)
    }

    @Test
    fun drawsEmptyLight() = capture(ReviewQueueUiState.Ready(waiting = emptyList(), mine = emptyList()))

    @Test
    @Config(qualifiers = "+night")
    fun drawsEmptyDark() = capture(ReviewQueueUiState.Ready(waiting = emptyList(), mine = emptyList()))

    @Test
    fun drawsEmptyFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ReviewQueueUiState.Ready(waiting = emptyList(), mine = emptyList()))
    }

    private fun capture(state: ReviewQueueUiState) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DostepnyKampusTheme {
                ReviewQueueContent(state = state, onBack = {}, onOpen = {}, onClaim = {}, onRetry = {})
            }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        repeat(FRAMES) { compose.mainClock.advanceTimeByFrame() }
        shadowOf(Looper.getMainLooper()).idle()
        compose.onRoot().captureToImage()
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        const val SETTLE_MS = 1_000L
        const val FRAMES = 5
    }
}
