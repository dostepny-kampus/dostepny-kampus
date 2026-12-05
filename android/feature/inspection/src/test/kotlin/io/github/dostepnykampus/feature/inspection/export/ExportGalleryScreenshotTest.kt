/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.inspection.export

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.export.ExportFormat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Zrzuty K3 do galerii ekranów: motyw jasny, ciemny i czcionka 200%. Wymagania: US13, NFR-17, NFR-50 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class ExportGalleryScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsIdleLight() = draw(ExportUiState())

    @Test
    @Config(qualifiers = "+night")
    fun drawsIdleDark() = draw(ExportUiState())

    @Test
    fun drawsIdleFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(ExportUiState())
    }

    @Test
    fun drawsSavedLight() = draw(ExportUiState(stage = ExportStage.SAVED))

    @Test
    @Config(qualifiers = "+night")
    fun drawsSavedDark() = draw(ExportUiState(stage = ExportStage.SAVED))

    @Test
    fun drawsSavedFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(ExportUiState(stage = ExportStage.SAVED))
    }

    @Test
    fun drawsFailedLight() = draw(ExportUiState(format = ExportFormat.CSV, stage = ExportStage.SERVER_ERROR))

    @Test
    @Config(qualifiers = "+night")
    fun drawsFailedDark() = draw(ExportUiState(format = ExportFormat.CSV, stage = ExportStage.SERVER_ERROR))

    @Test
    fun drawsFailedFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(ExportUiState(format = ExportFormat.CSV, stage = ExportStage.SERVER_ERROR))
    }

    @Test
    fun drawsLoadingLight() = draw(ExportUiState(stage = ExportStage.LOADING))

    @Test
    @Config(qualifiers = "+night")
    fun drawsLoadingDark() = draw(ExportUiState(stage = ExportStage.LOADING))

    @Test
    fun drawsLoadingFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(ExportUiState(stage = ExportStage.LOADING))
    }

    @Test
    fun drawsEmptyLight() = draw(ExportUiState(stage = ExportStage.EMPTY))

    @Test
    @Config(qualifiers = "+night")
    fun drawsEmptyDark() = draw(ExportUiState(stage = ExportStage.EMPTY))

    @Test
    fun drawsEmptyFont200() {
        RuntimeEnvironment.setFontScale(2f)
        draw(ExportUiState(stage = ExportStage.EMPTY))
    }

    private fun draw(state: ExportUiState) {
        val isLoading = state.stage == ExportStage.LOADING
        if (isLoading) compose.mainClock.autoAdvance = false
        compose.setContent {
            DostepnyKampusTheme {
                ExportContent(
                    state = state,
                    actions = ExportActions(onBack = {}, onLeave = {}),
                    onChoose = {},
                    onDownload = {},
                )
            }
        }
        if (isLoading) compose.mainClock.advanceTimeBy(FRAME_MS) else compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        const val FRAME_MS = 100L
    }
}
