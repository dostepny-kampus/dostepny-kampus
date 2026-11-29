/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.step

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Wskaźnik kroków: odcinki wykonanych kroków wypełnione, a TalkBack czyta napis z postępem.
 *
 * Wymagania: US4.1, US5.1, NFR-18
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class StepProgressTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Pod napisem pasek z tylu odcinków, ile jest kroków; wykonane odcinki są wypełnione. Wymagania: NFR-21 */
    @Test
    fun fillsProgressSegments() {
        var step by mutableIntStateOf(1)
        compose.setContent { DostepnyKampusTheme { Progress(step) } }
        (1..COUNT).forEach { current ->
            step = current
            compose.onAllNodesWithTag(STEP_DONE_TAG, useUnmergedTree = true).assertCountEquals(current)
            compose.onAllNodesWithTag(STEP_AHEAD_TAG, useUnmergedTree = true).assertCountEquals(COUNT - current)
        }
    }

    /** Wskaźnik ma dla TalkBack napis i postęp, nie sam kolor. Wymagania: NFR-18 */
    @Test
    fun describesProgress() {
        compose.setContent { DostepnyKampusTheme { Progress(2) } }
        val progress = ProgressBarRangeInfo(current = 2f, range = 0f..3f, steps = 2)
        compose
            .onNodeWithText(label(2))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, progress))
    }

    @Composable
    private fun Progress(step: Int) {
        StepProgress(step = step, count = COUNT, label = label(step))
    }

    private fun label(step: Int): String = "Krok $step z $COUNT"

    private companion object {
        const val COUNT = 3
    }
}
