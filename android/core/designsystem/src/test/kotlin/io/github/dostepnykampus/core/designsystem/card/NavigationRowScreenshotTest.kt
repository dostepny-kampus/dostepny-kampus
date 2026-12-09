/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.NavigationIcons
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Zrzut wiersza nawigacji z ikoną i szewronem w układzie RTL.
 *
 * Wymagania: NFR-17, NFR-18, NFR-21
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h400dp-xhdpi")
class NavigationRowScreenshotTest {
    @Test
    fun drawsNavigationRowsInRtl() {
        captureRoboImage {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                DostepnyKampusTheme {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(Odstepy.m),
                    ) {
                        GroupContainer(title = "Nawigacja") {
                            NavigationRow(
                                label = "Moje zgłoszenia",
                                onClick = {},
                                leadingIcon = NavigationIcons.Account,
                            )
                            HorizontalDivider()
                            NavigationRow(
                                label = "Wyloguj się",
                                onClick = {},
                                leadingIcon = NavigationIcons.Help,
                                opensScreen = false,
                            )
                            HorizontalDivider()
                            NavigationRow(onClick = {}) {
                                Column {
                                    Text(text = "Wejście główne", style = MaterialTheme.typography.titleMedium)
                                    Text(text = "Od ul. Wyspiańskiego", style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
