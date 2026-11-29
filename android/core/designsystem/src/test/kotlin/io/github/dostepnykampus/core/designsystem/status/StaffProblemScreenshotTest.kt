/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.status

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Stan wspólny ról pracowniczych „Bez internetu” w obu motywach: nagłówek, komunikat i kompaktowy przycisk obrysowany.
 *
 * Wymagania: NFR-50, NFR-17, NFR-16
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h400dp-xhdpi")
class StaffProblemScreenshotTest {
    @Test
    fun drawsOfflineLight() {
        capture()
    }

    @Test
    @Config(qualifiers = "+night")
    fun drawsOfflineDark() {
        capture()
    }

    private fun capture() {
        captureRoboImage {
            DostepnyKampusTheme {
                Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer) {
                    StaffProblemMessage(problem = StaffProblem.OFFLINE, onAction = {})
                }
            }
        }
    }
}
