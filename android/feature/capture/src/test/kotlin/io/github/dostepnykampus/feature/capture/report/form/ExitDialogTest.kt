/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.report.form

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val QUESTION = "Wyjść bez zapisu?"

private const val EXIT = "Wyjdź bez zapisu"

/** Okno „Wyjść bez zapisu?” w niskim oknie przy dużej czcionce. Wymagania: US7.4, NFR-22, NFR-23 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp", fontScale = 2f)
class ExitDialogTest {
    @get:Rule
    val compose = createComposeRule()

    /** Okno 800 × 360 dp przy czcionce 200%: pytanie, opis i „Wyjdź bez zapisu” dają się przewinąć do widoku. */
    @Test
    fun scrollsWholeTextInLowWindow() {
        var exits = 0
        compose.setContent { DostepnyKampusTheme { ExitDialog(onConfirmExit = { exits++ }, onStay = {}) } }

        compose.onNodeWithText(QUESTION).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Wpisane pola nie zostaną zapisane.").performScrollTo().assertIsDisplayed()
        val exit = compose.onNodeWithText(EXIT).performScrollTo()
        exit.assertIsDisplayed()
        exit.performClick()
        assertEquals("„Wyjdź bez zapisu” działa po przewinięciu", 1, exits)
    }
}
