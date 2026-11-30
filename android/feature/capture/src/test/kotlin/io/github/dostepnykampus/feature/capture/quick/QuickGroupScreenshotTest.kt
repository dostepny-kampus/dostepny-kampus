/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import android.Manifest
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.location.PositionSource
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.feature.capture.navigation.ReportRoute
import io.github.dostepnykampus.feature.capture.navigation.ReportStep
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Zrzuty wyboru grupy po powrocie do kroku 2 V4. Wymagania: US4.8, NFR-18, NFR-20 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h850dp-xhdpi")
class QuickGroupScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsLightSelection() {
        capture()
    }

    @Test
    @Config(qualifiers = "+night")
    fun drawsDarkSelection() {
        capture()
    }

    @Test
    @Config(qualifiers = "w390dp-h1140dp-xhdpi", fontScale = 2f)
    fun drawsSelectionAtFont200() {
        capture()
    }

    private fun capture() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        val route = mutableStateOf(ReportRoute(step = ReportStep.GROUP, group = BarrierGroup.TOILETS))
        val actions = QuickReportActions(onNext = {}, onSent = {}, onBack = {}, onBackToMap = {})
        val send = quickSendModel(positions = PositionSource { flowOf() }, saver = { _, _, _ -> })
        compose.showQuickReport(route = route, actions = actions, send = send)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }
}
