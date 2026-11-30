/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Rodzaj arkusza nad mapą według tabeli „Niskie i szerokie okno”.
 *
 * Wymagania: NFR-22, NFR-51, NFR-53
 *
 * @property isFullWithLargeText przy dużej czcionce arkusz zajmuje cały ekran także w wąskim i wysokim oknie
 */
public enum class SheetKind(internal val isFullWithLargeText: Boolean) {
    /** Karta budynku V2; jej tryb przy dużej czcionce wybiera sama karta. */
    Card(isFullWithLargeText = false),

    /** Arkusz znaku: bariera, winda, toaleta, schody, znak planu, „Który budynek?”, panel terenu i legenda. */
    Sign(isFullWithLargeText = false),

    /** Arkusz wejścia. */
    Entrance(isFullWithLargeText = true),
}

/**
 * Okno aplikacji widziane przez układ ekranów: tryb [fit], szerokość [width], wysokość [height] i szerokość mapy
 * [mapWidth] (okno bez paska nawigacji z boku). Jedyne miejsce, z którego ekrany biorą rozmiar okna i sposób
 * pokazania arkusza.
 *
 * Wymagania: NFR-22, NFR-51, NFR-53
 */
public data class WindowLayout(val fit: LayoutFit, val width: Dp, val height: Dp, val mapWidth: Dp) {
    /** Okno szerokie, od [WideWindowWidth]. */
    public val isWide: Boolean
        get() = width >= WideWindowWidth

    /** Sposób pokazania arkusza rodzaju [kind] w tym oknie. */
    public fun placement(kind: SheetKind): SheetPlacement =
        sheetPlacement(
            fit = fit,
            windowWidth = width,
            mapWidth = mapWidth,
            isFullWithLargeText = kind.isFullWithLargeText,
        )
}

/** Okno podane przez powłokę aplikacji; `null` poza nią, np. w teście jednego ekranu. */
public val LocalWindowLayout: ProvidableCompositionLocal<WindowLayout?> = staticCompositionLocalOf { null }

/**
 * Bieżące okno: podane przez powłokę aplikacji albo, poza nią, liczone z okna bez paska nawigacji z boku.
 *
 * Wymagania: NFR-22, NFR-51
 */
@Composable
@ReadOnlyComposable
public fun currentWindowLayout(): WindowLayout = LocalWindowLayout.current ?: windowLayout(sideBar = 0.dp)

/**
 * Okno z kompozycji, gdy mapę zwęża pasek nawigacji z boku szerokości [sideBar].
 *
 * Wymagania: NFR-22, NFR-51
 */
@Composable
@ReadOnlyComposable
public fun windowLayout(sideBar: Dp): WindowLayout {
    val size = LocalWindowInfo.current.containerSize
    val (width, height) = with(LocalDensity.current) { size.width.toDp() to size.height.toDp() }
    return WindowLayout(fit = currentLayoutFit(), width = width, height = height, mapWidth = width - sideBar)
}
