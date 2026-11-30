/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pasek nawigacji z boku w szerokim oknie i w każdym niskim oknie, a pasek dolny w wąskim i wysokim oknie.
 *
 * Wymagania: NFR-22, NFR-51
 */
class SideNavigationTest {
    @Test
    fun picksSideBarForLowOrWideWindow() {
        val sides =
            listOf(
                hasSideNavigation(windowWidth = 599.dp, fit = LayoutFit.forWindow(height = 479.dp, fontScale = 1f)),
                hasSideNavigation(windowWidth = 599.dp, fit = LayoutFit.forWindow(height = 480.dp, fontScale = 1f)),
                hasSideNavigation(windowWidth = 600.dp, fit = LayoutFit.forWindow(height = 800.dp, fontScale = 1f)),
                hasSideNavigation(windowWidth = 360.dp, fit = LayoutFit.forWindow(height = 800.dp, fontScale = 2f)),
            )
        assertEquals("599×479, 599×480, 600×800, 360×800 przy 200%", listOf(true, false, true, false), sides)
    }
}
