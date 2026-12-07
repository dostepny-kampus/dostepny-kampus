/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Zrzuty R1 „Zgłoszenia do sprawdzenia” z mapą „Do sprawdzenia”, jasny, ciemny i przy czcionce 200 %.
 *
 * Wymagania: US10.4, US10.7, NFR-20, NFR-53
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1800dp-xhdpi")
class ReviewQueueMapScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsLightMap() {
        capture()
    }

    @Test
    @Config(qualifiers = "+night")
    fun drawsDarkMap() {
        capture()
    }

    @Test
    fun drawsMapAtFont200() {
        RuntimeEnvironment.setFontScale(2f)
        capture()
    }

    private fun capture() {
        compose.mainClock.autoAdvance = false
        compose.setQueueContent()
        compose.onNodeWithText("Pokaż mapę").performSemanticsAction(SemanticsActions.OnClick)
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
