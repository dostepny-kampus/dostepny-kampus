/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.layout.LayoutFit
import io.github.dostepnykampus.core.designsystem.layout.SheetKind
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.designsystem.layout.SideBarWidth
import io.github.dostepnykampus.core.designsystem.layout.WindowLayout
import io.github.dostepnykampus.core.designsystem.layout.currentWindowLayout
import io.github.dostepnykampus.core.designsystem.layout.hasSideNavigation
import io.github.dostepnykampus.core.designsystem.layout.placement
import io.github.dostepnykampus.feature.map.building.CardMode
import kotlin.math.roundToInt

/** Tryb karty z trasy: `Large` przy dużej czcionce trybu [fit], inaczej `Expanded`. Wymagania: US2.9, NFR-20 */
internal fun cardModeFor(fit: LayoutFit): CardMode = if (fit.isLargeText) CardMode.Large else CardMode.Expanded

/** Bieżące okno aplikacji dla trybu karty V2: tryb układu [fit] i szerokość [widthDp]. */
internal data class CardWindow(val fit: LayoutFit, val widthDp: Int)

/**
 * Tryb karty V2 w oknie: `Direct` na cały ekran, `Expanded` z boku mapy, a od dołu jak [cardModeFor].
 *
 * Wymagania: NFR-51, NFR-22
 */
internal fun CardWindow.cardMode(): CardMode =
    when (placement) {
        SheetPlacement.Full -> CardMode.Direct
        SheetPlacement.Side -> CardMode.Expanded
        SheetPlacement.Bottom -> cardModeFor(fit)
    }

/**
 * Sposób pokazania karty V2 w oknie: z boku, gdy obok zostaje mapa szerokości co najmniej 320 dp, na cały ekran
 * w pozostałych oknach szerokich i niskich, a od dołu w wąskim wysokim oknie, także przy dużej czcionce. Mapa ma
 * szerokość okna bez paska nawigacji z boku.
 *
 * Wymagania: NFR-51, NFR-22, NFR-20
 */
internal val CardWindow.placement: SheetPlacement
    get() {
        val width = widthDp.dp
        val bar = if (hasSideNavigation(windowWidth = width, fit = fit)) SideBarWidth else 0.dp
        return WindowLayout(fit = fit, width = width, height = 0.dp, mapWidth = width - bar).placement(SheetKind.Card)
    }

/** Bieżące okno z kompozycji, więc tryb karty idzie za obrotem i zmianą czcionki w trakcie (UI-05). */
@Composable
@ReadOnlyComposable
internal fun currentCardWindow(): CardWindow {
    val window = currentWindowLayout()
    return CardWindow(window.fit, window.width.value.roundToInt())
}
