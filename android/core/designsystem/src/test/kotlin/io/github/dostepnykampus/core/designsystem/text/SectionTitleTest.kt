/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.text

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tytuł sekcji: widoczny i znany TalkBackowi jako nagłówek.
 *
 * Wymagania: NFR-18
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class SectionTitleTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun marksHeading() {
        compose.setContent { DostepnyKampusTheme { SectionTitle(TEXT) } }
        compose.onNodeWithText(TEXT).assertIsDisplayed().assert(isHeading())
    }

    private companion object {
        const val TEXT = "Format pliku"
    }
}
