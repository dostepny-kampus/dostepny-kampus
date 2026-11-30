/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.dialog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val Texts =
    DataLossTexts(
        question = "Wyjść bez zapisu?",
        text = "Wpisane pola nie zostaną zapisane.",
        leave = "Wyjdź bez zapisu",
        stay = "Wróć do formularza",
    )

/** Okno pytania przed utratą danych wspólne dla C2, C6, C7 i V4. Wymagania: US7.4, NFR-23, N6 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class DataLossDialogTest {
    @get:Rule
    val compose = createComposeRule()

    /** Przyciski tej samej szerokości jeden pod drugim, wyjście wyżej; każdy woła swoją czynność. */
    @Test
    fun stacksLeaveAboveStay() {
        var leaves = 0
        var stays = 0
        compose.setContent {
            DostepnyKampusTheme { DataLossDialog(texts = Texts, onLeave = { leaves++ }, onStay = { stays++ }) }
        }

        compose.onNodeWithText(Texts.question).assertIsDisplayed()
        compose.onNodeWithText(Texts.text).assertIsDisplayed()
        val leave = compose.onNodeWithText(Texts.leave, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val stay = compose.onNodeWithText(Texts.stay, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("wyjście stoi nad powrotem", leave.bottom <= stay.top)
        compose.onNodeWithText(Texts.leave).performClick()
        compose.onNodeWithText(Texts.stay).performClick()
        assertEquals("„Wyjdź bez zapisu” woła wyjście raz", 1, leaves)
        assertEquals("„Wróć do formularza” woła powrót raz", 1, stays)
    }
}
