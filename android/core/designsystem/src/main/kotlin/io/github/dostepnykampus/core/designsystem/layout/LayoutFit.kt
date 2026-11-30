/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.LARGE_FONT_SCALE

/**
 * Najmniejsza wysokość okna, od której okno nie jest niskie; niższe ma każdy telefon w poziomie (klasa wysokości
 * „compact” Androida).
 *
 * Wymagania: NFR-20, NFR-22, NFR-52
 */
public val ShortWindowHeight: Dp = 480.dp

/**
 * Tryb układu ekranu: niskie okno (wysokość poniżej [ShortWindowHeight]) i duża czcionka (skala co najmniej
 * [LARGE_FONT_SCALE]). Jedyne miejsce, w którym układ ekranu zależy od wysokości okna i skali czcionki.
 *
 * Wymagania: NFR-20, NFR-22, NFR-52
 *
 * @property isShortWindow okno niższe niż [ShortWindowHeight]
 * @property isLargeText skala czcionki co najmniej [LARGE_FONT_SCALE]
 */
public enum class LayoutFit(public val isShortWindow: Boolean, public val isLargeText: Boolean) {
    /** Okno co najmniej [ShortWindowHeight] wysokości i zwykła czcionka. */
    Regular(isShortWindow = false, isLargeText = false),

    /** Niskie okno i zwykła czcionka, np. telefon w poziomie. */
    ShortWindow(isShortWindow = true, isLargeText = false),

    /** Duża czcionka w oknie co najmniej [ShortWindowHeight] wysokości. */
    LargeText(isShortWindow = false, isLargeText = true),

    /** Niskie okno i duża czcionka. */
    ShortLargeText(isShortWindow = true, isLargeText = true),
    ;

    /** Wybór trybu z wymiarów okna. */
    public companion object {
        /** Tryb dla okna o wysokości [height] i skali czcionki [fontScale]. */
        public fun forWindow(height: Dp, fontScale: Float): LayoutFit {
            val isShort = height < ShortWindowHeight
            val isLarge = fontScale >= LARGE_FONT_SCALE
            return entries.first { it.isShortWindow == isShort && it.isLargeText == isLarge }
        }
    }
}

/** Tryb układu bieżącego okna; zmienia się z obrotem i ze zmianą czcionki. */
@Composable
@ReadOnlyComposable
public fun currentLayoutFit(): LayoutFit {
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val height = with(density) { windowHeight.toDp() }
    return LayoutFit.forWindow(height = height, fontScale = density.fontScale)
}
