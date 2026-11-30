/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Sposób pokazania arkusza nad mapą: każda komórka tabeli okien i czcionek oraz granice 600 dp szerokości okna,
 * 680 dp szerokości mapy (360 dp arkusza i 320 dp mapy obok) i 480 dp wysokości.
 *
 * Wymagania: NFR-22, NFR-51, NFR-53
 */
class SheetPlacementTest {
    /** Wąskie i wysokie okno: od dołu, a przy dużej czcionce karty i arkusz wejścia na cały ekran. */
    @Test
    fun narrowTallShowsFromBottom() {
        val placements =
            listOf(
                place(fit = LayoutFit.Regular, window = 360.dp, isFullWithLargeText = true),
                place(fit = LayoutFit.Regular, window = 360.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.LargeText, window = 360.dp, isFullWithLargeText = true),
                place(fit = LayoutFit.LargeText, window = 360.dp, isFullWithLargeText = false),
            )
        val expected = listOf(SheetPlacement.Bottom, SheetPlacement.Bottom, SheetPlacement.Full, SheetPlacement.Bottom)
        assertEquals("wąskie i wysokie okno", expected, placements)
    }

    /** Szerokie okno z 320 dp mapy obok arkusza: z boku, a przy dużej czcionce na cały ekran. */
    @Test
    fun wideShowsBesideMap() {
        val placements =
            listOf(
                place(fit = LayoutFit.ShortWindow, window = 800.dp, map = 720.dp, isFullWithLargeText = true),
                place(fit = LayoutFit.ShortWindow, window = 800.dp, map = 720.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.Regular, window = 840.dp, map = 760.dp, isFullWithLargeText = true),
                place(fit = LayoutFit.ShortLargeText, window = 800.dp, map = 720.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.LargeText, window = 840.dp, map = 760.dp, isFullWithLargeText = true),
            )
        val expected =
            listOf(
                SheetPlacement.Side,
                SheetPlacement.Side,
                SheetPlacement.Side,
                SheetPlacement.Full,
                SheetPlacement.Full,
            )
        assertEquals("szerokie okno z mapą obok arkusza", expected, placements)
    }

    /** Niskie i wąskie okno albo szerokie bez 320 dp mapy obok arkusza: cały ekran przy każdej czcionce. */
    @Test
    fun otherWindowsShowFull() {
        val placements =
            listOf(
                place(fit = LayoutFit.ShortWindow, window = 560.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.ShortLargeText, window = 560.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.ShortWindow, window = 640.dp, map = 560.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.Regular, window = 600.dp, map = 600.dp, isFullWithLargeText = false),
            )
        assertEquals("pozostałe okna", List(placements.size) { SheetPlacement.Full }, placements)
    }

    /** Granice: 599 i 600 dp szerokości okna, 679 i 680 dp szerokości mapy. */
    @Test
    fun switchesAtBoundaries() {
        val placements =
            listOf(
                place(fit = LayoutFit.Regular, window = 599.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.Regular, window = 680.dp, map = 680.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.ShortWindow, window = 760.dp, map = 679.dp, isFullWithLargeText = false),
                place(fit = LayoutFit.ShortWindow, window = 760.dp, map = 680.dp, isFullWithLargeText = false),
            )
        val expected =
            listOf(SheetPlacement.Bottom, SheetPlacement.Side, SheetPlacement.Full, SheetPlacement.Side)
        assertEquals("granice szerokości", expected, placements)
    }

    private fun place(fit: LayoutFit, window: Dp, map: Dp = window, isFullWithLargeText: Boolean): SheetPlacement =
        sheetPlacement(fit = fit, windowWidth = window, mapWidth = map, isFullWithLargeText = isFullWithLargeText)
}
