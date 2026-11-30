/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.marking

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.core.model.submission.BarrierType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val CLOSE = "Zamknij"

private const val PICK = "Wybierz typ bariery"

/** Panel typu bariery w budżecie wysokości nagłówka. Wymagania: NFR-52, NFR-22, US7.1 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp", fontScale = 2f)
class BarrierTypePanelTest {
    @get:Rule
    val compose = createComposeRule()

    /** Okno 800 × 360 dp przy czcionce 200%: nagłówek z „Zamknij” ponad 25% okna przewija się z listą typów. */
    @Test
    fun scrollsHeaderOverBudget() {
        open()
        compose.onNodeWithText(CLOSE).assertIsDisplayed()
        compose.onNodeWithText(lastType()).performScrollTo()

        compose.onNodeWithText(CLOSE).assertIsNotDisplayed()
    }

    /** Okno 360 × 800 dp przy czcionce 100%: nagłówek mieści się w 25% okna i stoi nad przewijaną listą. */
    @Test
    @Config(qualifiers = "w360dp-h800dp", fontScale = 1f)
    fun keepsHeaderWithinBudget() {
        open()
        val before = compose.onNodeWithText(CLOSE).getUnclippedBoundsInRoot()
        compose.onNodeWithText(lastType()).performScrollTo()

        assertEquals("„Zamknij” bez ruchu", before, compose.onNodeWithText(CLOSE).getUnclippedBoundsInRoot())
    }

    private fun lastType(): String {
        val group = BarrierGroup.entries.last()
        val type = BarrierType.entries.last { it.group == group }
        return ApplicationProvider.getApplicationContext<Context>().getString(type.nameRes())
    }

    private fun open() {
        compose.setContent { DostepnyKampusTheme { BarrierTypeField(type = null, onPick = {}) } }
        compose.onNodeWithText(PICK).performClick()
        compose.waitForIdle()
    }
}
