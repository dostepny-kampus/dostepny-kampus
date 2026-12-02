/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.layout.readableWidth

/**
 * Ramka karty V2 w oknie w trybie [mode]: karta z boku mapy ([CardMode.Expanded]) ma szerokość arkusza, pozostałe
 * kolumnę czytania; każda karta poza małą ([CardMode.Compact]) wypełnia całe miejsce. Karta na cały ekran od razu
 * ([CardMode.Direct]) nie stoi w arkuszu, więc sama zaczyna się pod paskiem stanu.
 *
 * Wymagania: NFR-51, NFR-17, US2.8, US2.9
 */
@Composable
internal fun Modifier.cardFrame(mode: CardMode): Modifier {
    val column = if (mode == CardMode.Expanded) this else readableWidth()
    val full = if (mode == CardMode.Direct) column.windowInsetsPadding(StatusBar) else column
    return if (mode != CardMode.Compact) full.fillMaxSize() else column
}

private val StatusBar: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
