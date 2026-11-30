/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy

/**
 * Najmniejsza szerokość szerokiego okna, np. telefonu w poziomie: od niej pasek nawigacji stoi z boku, tekst ma
 * kolumnę czytania, a karta budynku i arkusz wejścia zajmują cały ekran. Jedna wartość dla wszystkich układów, żeby
 * przełączały się przy tej samej szerokości.
 *
 * Wymagania: NFR-22, NFR-51
 */
public val WideWindowWidth: Dp = 600.dp

/**
 * Czy pasek nawigacji stoi z boku ekranu: w oknie szerokim od [WideWindowWidth] i w każdym niskim oknie ([fit]), gdzie
 * pasek dolny zabrałby wysokość treści.
 *
 * Wymagania: NFR-22, NFR-51
 */
public fun hasSideNavigation(windowWidth: Dp, fit: LayoutFit): Boolean =
    windowWidth >= WideWindowWidth || fit.isShortWindow

/** Szerokość pozycji paska nawigacji z boku. */
internal val SideBarItemWidth: Dp = 80.dp

/**
 * Szerokość paska nawigacji z boku bez wcięcia na wycięcie ekranu: pozycja, odstępy od krawędzi i krawędź po stronie
 * treści.
 *
 * Wymagania: NFR-22, NFR-51
 */
public val SideBarWidth: Dp = SideBarItemWidth + Odstepy.s * 2 + Obramowania.ramka
