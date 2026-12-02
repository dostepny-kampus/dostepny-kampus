/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.layout.readableWidth

/**
 * Ramka karty V2 w oknie w trybie [mode]: karta z boku mapy ([CardMode.Expanded]) ma szerokość arkusza, pozostałe
 * kolumnę czytania; każda karta poza małą ([CardMode.Compact]) wypełnia całe miejsce.
 *
 * Wymagania: NFR-51, US2.8, US2.9
 */
internal fun Modifier.cardFrame(mode: CardMode): Modifier {
    val column = if (mode == CardMode.Expanded) this else readableWidth()
    return if (mode != CardMode.Compact) column.fillMaxSize() else column
}
