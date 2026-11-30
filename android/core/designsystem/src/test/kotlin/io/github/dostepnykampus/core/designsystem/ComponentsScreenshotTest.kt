/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.bar.BackHeader
import io.github.dostepnykampus.core.designsystem.bar.PinnedActionBar
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton
import io.github.dostepnykampus.core.designsystem.bar.PinnedButtonKind
import io.github.dostepnykampus.core.designsystem.card.GroupContainer
import io.github.dostepnykampus.core.designsystem.marking.MarkingSign
import io.github.dostepnykampus.core.model.building.EntranceMarking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Wygląd komponentów w obu motywach, dużej czcionce i układzie od prawej do lewej.
 *
 * Wymagania: NFR-16, NFR-21, NFR-17, NFR-20, NFR-15
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp-xhdpi")
class ComponentsScreenshotTest {
    @Test
    fun drawsLightTheme() {
        captureComponents()
    }

    @Test
    @Config(qualifiers = "+night")
    fun drawsDarkTheme() {
        captureComponents()
    }

    @Test
    fun drawsFont200() {
        RuntimeEnvironment.setFontScale(2f)
        captureComponents()
    }

    @Test
    fun drawsBackInRtl() {
        captureComponents(LayoutDirection.Rtl)
    }

    private fun captureComponents(layoutDirection: LayoutDirection = LayoutDirection.Ltr) {
        captureRoboImage {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                Components()
            }
        }
    }

    @Composable
    private fun Components() {
        DostepnyKampusTheme {
            Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
                BackHeader(title = "A-1", onBack = {})
                GroupContainer(title = "Wejścia", modifier = Modifier.padding(horizontal = Odstepy.m)) {
                    Text(text = "Wejście dostosowane", style = MaterialTheme.typography.titleMedium)
                    EntranceMarking.entries.forEach {
                        MarkingSign(marking = it, modifier = Modifier.padding(vertical = Odstepy.xs))
                    }
                }
                PinnedActionBar(modifier = Modifier.padding(top = Odstepy.l)) {
                    PinnedButton(text = "Zgłoś barierę", onClick = {}, modifier = Modifier.weight(3f))
                    PinnedButton(
                        text = "Pokaż na mapie",
                        onClick = {},
                        modifier = Modifier.weight(2f),
                        kind = PinnedButtonKind.Outlined,
                    )
                }
                PinnedActionBar(modifier = Modifier.padding(top = Odstepy.l)) {
                    PinnedButton(text = "Wyślij", onClick = {}, modifier = Modifier.fillMaxWidth())
                    PinnedButton(
                        text = "Anuluj",
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        kind = PinnedButtonKind.Outlined,
                    )
                }
            }
        }
    }
}
