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

private val RailWidth = 80.dp

/**
 * Sposób pokazania arkusza nad mapą według tabeli „Niskie i szerokie okno”: rodzaj arkusza, okno i czcionka.
 *
 * Wymagania: NFR-22, NFR-51, NFR-53
 */
class WindowLayoutTest {
    /** Wiersz tabeli: wąskie i wysokie okno, zwykła czcionka → każdy arkusz od dołu. */
    @Test
    fun showsBottomInNarrowTall() {
        val window = window(LayoutFit.Regular, width = 360.dp, height = 800.dp)

        assertAll(
            window = window,
            card = SheetPlacement.Bottom,
            sign = SheetPlacement.Bottom,
            entrance = SheetPlacement.Bottom,
        )
    }

    /** Wiersz tabeli: wąskie i wysokie okno, duża czcionka → arkusz wejścia na cały ekran, pozostałe od dołu. */
    @Test
    fun showsEntranceFullWithLargeText() {
        val window = window(LayoutFit.LargeText, width = 360.dp, height = 800.dp)

        assertAll(
            window = window,
            card = SheetPlacement.Bottom,
            sign = SheetPlacement.Bottom,
            entrance = SheetPlacement.Full,
        )
    }

    /** Wiersz tabeli: szerokie okno z co najmniej 320 dp mapy obok, zwykła czcionka → arkusz z boku. */
    @Test
    fun showsBesideMapInWideWindow() {
        val window = window(fit = LayoutFit.Regular, width = 1000.dp, height = 800.dp, sideBar = RailWidth)

        assertAll(
            window = window,
            card = SheetPlacement.Side,
            sign = SheetPlacement.Side,
            entrance = SheetPlacement.Side,
        )
    }

    /** Wiersz tabeli: szerokie okno z mapą obok, duża czcionka → na cały ekran. */
    @Test
    fun showsFullInWideLargeText() {
        val window = window(fit = LayoutFit.LargeText, width = 1000.dp, height = 800.dp, sideBar = RailWidth)

        assertAll(
            window = window,
            card = SheetPlacement.Full,
            sign = SheetPlacement.Full,
            entrance = SheetPlacement.Full,
        )
    }

    /** Wiersz tabeli: szerokie okno bez 320 dp mapy obok arkusza, np. telefon 640 × 360 dp → na cały ekran. */
    @Test
    fun showsFullWithoutMapBeside() {
        val window = window(fit = LayoutFit.ShortWindow, width = 640.dp, height = 360.dp, sideBar = RailWidth)

        assertAll(
            window = window,
            card = SheetPlacement.Full,
            sign = SheetPlacement.Full,
            entrance = SheetPlacement.Full,
        )
    }

    /** Wiersz tabeli: niskie i wąskie okno → na cały ekran. */
    @Test
    fun showsFullInShortNarrowWindow() {
        val window = window(LayoutFit.ShortWindow, width = 560.dp, height = 360.dp)

        assertAll(
            window = window,
            card = SheetPlacement.Full,
            sign = SheetPlacement.Full,
            entrance = SheetPlacement.Full,
        )
    }

    private fun window(fit: LayoutFit, width: Dp, height: Dp, sideBar: Dp = 0.dp) =
        WindowLayout(fit = fit, width = width, height = height, mapWidth = width - sideBar)

    private fun assertAll(window: WindowLayout, card: SheetPlacement, sign: SheetPlacement, entrance: SheetPlacement) {
        assertEquals("karta", card, window.placement(SheetKind.Card))
        assertEquals("znak", sign, window.placement(SheetKind.Sign))
        assertEquals("wejście", entrance, window.placement(SheetKind.Entrance))
    }
}
