/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.status

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Wynik czynności dostaje fokus po pojawieniu się albo po zmianie, a stan z otwarcia ekranu nie.
 *
 * Wymagania: NFR-18
 */
@RunWith(RobolectricTestRunner::class)
class FocusedResultTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Ekran wyniku po „Wyślij”: tekst dostaje fokus od razu. */
    @Test
    fun focusesNewResult() {
        compose.setContent { DostepnyKampusTheme { FocusedResult(result = Unit, isNew = true) { Text(SENT) } } }

        compose.onNodeWithText(SENT).assertIsFocused()
    }

    /** Stan pokazany przy otwarciu ekranu nie zabiera fokusu. */
    @Test
    fun leavesShownStateUnfocused() {
        compose.setContent { DostepnyKampusTheme { FocusedResult(result = false, isNew = false) { Text(STATE) } } }

        compose.onNode(hasText(STATE) and isFocused()).assertDoesNotExist()
    }

    /** „Oznacz jako obejrzane”: zmiana stanu przenosi fokus na nowy stan. */
    @Test
    fun focusesChangedResult() {
        val marked = mutableStateOf(false)
        compose.setContent {
            DostepnyKampusTheme { FocusedResult(result = marked.value, isNew = false) { Text(STATE) } }
        }

        marked.value = true

        compose.onNodeWithText(STATE).assertIsFocused()
    }
}

private const val SENT = "Dziękujemy."

private const val STATE = "Obejrzane"
