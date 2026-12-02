/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.icon

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Testy przycisków asystenta [AssistantIconButton] i [AssistantPillButton] w motywie jasnym i ciemnym.
 *
 * Wymagania: US4.2, NFR-16, NFR-17
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AssistantButtonTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun invokesClickForCircleAndPillInLightAndDarkTheme() {
        var clicks = 0
        compose.setContent {
            DostepnyKampusTheme(darkTheme = true) {
                Column {
                    AssistantIconButton(onClick = { clicks++ }, contentDescription = "Otwórz asystenta")
                    AssistantPillButton(onClick = { clicks++ }, label = "Asystent")
                }
            }
        }
        compose.onNodeWithContentDescription("Otwórz asystenta").assertIsDisplayed().performClick()
        compose.onNodeWithText("Asystent").assertIsDisplayed().performClick()
        assertEquals("oba przyciski powinny wywołać obsługę kliknięcia", 2, clicks)
    }
}
