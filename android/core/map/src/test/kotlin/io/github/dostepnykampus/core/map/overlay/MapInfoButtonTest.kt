/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Przycisk „ⓘ” mapy z panelem ekranu, wspólny dla map V1 i R1. Wymagania: NFR-17, NFR-18 */
@RunWith(RobolectricTestRunner::class)
class MapInfoButtonTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Dotknięcie „ⓘ” otwiera panel nad przyciskiem, a drugie dotknięcie go zamyka. Wymagania: NFR-17 */
    @Test
    fun togglesThePanel() {
        compose.setContent { Info(hasPanel = true) }

        compose.onNodeWithContentDescription(NAME).performClick()
        compose.onNodeWithText(PANEL).assertExists()
        compose.onNodeWithContentDescription(NAME).performClick()
        compose.onNodeWithText(PANEL).assertDoesNotExist()
    }

    /** Bez panelu nad przyciskiem otwarty stan nie rysuje nic nad „ⓘ”. Wymagania: NFR-17 */
    @Test
    fun leavesPanelToScreen() {
        compose.setContent { Info(hasPanel = false) }

        compose.onNodeWithContentDescription(NAME).performClick()
        compose.onNodeWithText(PANEL).assertDoesNotExist()
        compose.onNodeWithContentDescription(NAME).assertExists()
    }

    @Composable
    private fun Info(hasPanel: Boolean) {
        var isOpen by remember { mutableStateOf(false) }
        val panel: @Composable (Modifier) -> Unit = { Text(text = PANEL, modifier = it) }
        MapInfoButton(isOpen = isOpen, onOpenChange = { isOpen = it }, panel = panel.takeIf { hasPanel })
    }

    private companion object {
        const val NAME = "Legenda i źródła mapy"
        const val PANEL = "Legenda"
    }
}
