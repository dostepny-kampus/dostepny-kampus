/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Szerokość arkusza z boku, przy prawej krawędzi mapy.
 *
 * Wymagania: NFR-22, NFR-51
 */
public val SideSheetWidth: Dp = 360.dp

/**
 * Najmniejsza szerokość mapy, która zostaje obok arkusza z boku; przy węższej arkusz zajmuje cały ekran.
 *
 * Wymagania: NFR-22, NFR-53
 */
public val MapBesideSheetWidth: Dp = 320.dp

/**
 * Sposób pokazania arkusza nad mapą: karty budynku, karty sali i arkuszy znaków.
 *
 * Wymagania: NFR-22, NFR-51, NFR-53
 */
public enum class SheetPlacement {
    /** Od dołu, nad mapą. */
    Bottom,

    /** Z boku, przy prawej krawędzi mapy, na całą jej wysokość, szerokości [SideSheetWidth]. */
    Side,

    /** Na cały ekran zamiast mapy. */
    Full,
}

/**
 * Sposób pokazania arkusza nad mapą. Wąskie i wysokie okno pokazuje arkusz od dołu, a przy dużej czcionce arkusz
 * [isFullWithLargeText] na cały ekran. Szerokie okno pokazuje arkusz z boku, gdy obok zostaje [MapBesideSheetWidth]
 * mapy, a przy dużej czcionce na cały ekran. Pozostałe okna pokazują arkusz na cały ekran.
 *
 * Wymagania: NFR-22, NFR-51, NFR-53
 *
 * @param fit tryb układu okna: niskie okno i duża czcionka
 * @param windowWidth szerokość okna; szerokie od [WideWindowWidth]
 * @param mapWidth szerokość mapy, czyli okna bez paska nawigacji z boku
 * @param isFullWithLargeText arkusz zajmuje przy dużej czcionce cały ekran także w wąskim i wysokim oknie, jak karta
 *   budynku, karta sali i arkusz wejścia
 */
public fun sheetPlacement(
    fit: LayoutFit,
    windowWidth: Dp,
    mapWidth: Dp,
    isFullWithLargeText: Boolean,
): SheetPlacement {
    // TODO(#4450): kontener arkuszy V1 wybiera sposób pokazania tą funkcją; karta V2 w #4451.
    val isWide = windowWidth >= WideWindowWidth
    val hasMapBeside = mapWidth - SideSheetWidth >= MapBesideSheetWidth
    val isFullInNarrow = fit.isLargeText && isFullWithLargeText
    return when {
        !isWide && !fit.isShortWindow && !isFullInNarrow -> SheetPlacement.Bottom
        isWide && hasMapBeside && !fit.isLargeText -> SheetPlacement.Side
        else -> SheetPlacement.Full
    }
}
