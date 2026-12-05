/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Zrzuty R1 do galerii ekranów: ładowanie z zatrzymanym zegarem animacji. Wymagania: US10.4, NFR-17 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1800dp-xhdpi")
class ReviewQueueLoadingGalleryScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsLoadingLight() = capture(ReviewQueueUiState.Loading)

    @Test
    @Config(qualifiers = "+night")
    fun drawsLoadingDark() = capture(ReviewQueueUiState.Loading)

    @Test
    fun drawsLoadingFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture(ReviewQueueUiState.Loading)
    }

    private fun capture(state: ReviewQueueUiState) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DostepnyKampusTheme {
                ReviewQueueContent(state = state, onBack = {}, onOpen = {}, onClaim = {}, onRetry = {})
            }
        }
        compose.mainClock.advanceTimeBy(FRAME_MS)
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        const val FRAME_MS = 100L
    }
}
