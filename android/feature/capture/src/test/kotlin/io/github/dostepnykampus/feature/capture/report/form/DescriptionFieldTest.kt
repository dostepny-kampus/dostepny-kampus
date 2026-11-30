/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.report.form

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pole „Opis” na C2 ma dla TalkBack nazwę jak tytuł nad nim, także z wpisanym tekstem.
 *
 * Wymagania: NFR-18, US7.3
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class DescriptionFieldTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun namesDescriptionField() {
        compose.setContent { DostepnyKampusTheme { DescriptionSection(text = "Wysoki próg", onEdit = {}) } }
        compose.onNode(hasSetTextAction()).assert(hasContentDescription("Opis"))
    }
}
