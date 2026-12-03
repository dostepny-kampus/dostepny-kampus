/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import io.github.dostepnykampus.app.navigation.sheet.CardWindow
import io.github.dostepnykampus.app.navigation.sheet.cardMode
import io.github.dostepnykampus.app.navigation.sheet.cardModeFor
import io.github.dostepnykampus.app.navigation.sheet.placement
import io.github.dostepnykampus.core.designsystem.layout.LayoutFit
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.feature.map.building.CardMode
import org.junit.Assert.assertEquals
import org.junit.Test

/** Wybór trybu i miejsca karty ze skali czcionki, szerokości i wysokości okna. Wymagania: US2.9, NFR-20, NFR-51 */
class CardModeTest {
    /**
     * Wiersz: V2 od skali czcionki 1,5 na cały ekran nad mapą z „Zamknij”; poniżej rozwinięty z małej karty.
     *
     * Wymagania: US2.9, NFR-20
     */
    @Test
    fun opensLargeForLargeFont() {
        val modes = listOf(LayoutFit.Regular, LayoutFit.LargeText).map { cardModeFor(fit = it) }
        assertEquals(listOf(CardMode.Expanded, CardMode.Large), modes)
    }

    /**
     * Wiersz: V2 w oknie szerokim bez 320 dp mapy obok karty albo niskim i wąskim → pełny ekran od razu; z boku mapy
     * karta rozwinięta; pionowo w węższym oknie przy skali czcionki co najmniej 1,5 karta na cały ekran nad mapą,
     * przy mniejszej mała karta rozwijana do pełnego ekranu.
     *
     * Wymagania: NFR-20, NFR-51, NFR-22
     */
    @Test
    fun opensDirectWithoutRoomBeside() {
        val modes =
            listOf(
                CardWindow(fit = LayoutFit.Regular, widthDp = 599),
                CardWindow(fit = LayoutFit.LargeText, widthDp = 360),
                CardWindow(fit = LayoutFit.Regular, widthDp = 600),
                CardWindow(fit = LayoutFit.ShortWindow, widthDp = 599),
                CardWindow(fit = LayoutFit.ShortWindow, widthDp = 800),
                CardWindow(fit = LayoutFit.ShortLargeText, widthDp = 800),
            ).map { it to it.cardMode() }
        val expected =
            listOf(
                CardMode.Expanded,
                CardMode.Large,
                CardMode.Direct,
                CardMode.Direct,
                CardMode.Expanded,
                CardMode.Direct,
            )
        assertEquals(modes.map { it.first }.zip(expected), modes)
    }

    /**
     * Wiersz: karta V2 z boku, gdy obok paska nawigacji z boku i karty 360 dp zostaje co najmniej 320 dp mapy, przy
     * zwykłej czcionce; bez tego miejsca na cały ekran; od dołu w wąskim wysokim oknie, także przy dużej czcionce.
     *
     * Wymagania: NFR-51, NFR-22, NFR-20
     */
    @Test
    fun placesCardBesideMapWithRoom() {
        val places =
            listOf(
                CardWindow(fit = LayoutFit.Regular, widthDp = 360),
                CardWindow(fit = LayoutFit.LargeText, widthDp = 360),
                CardWindow(fit = LayoutFit.ShortWindow, widthDp = 760),
                CardWindow(fit = LayoutFit.ShortWindow, widthDp = 800),
                CardWindow(fit = LayoutFit.Regular, widthDp = 1024),
                CardWindow(fit = LayoutFit.LargeText, widthDp = 1024),
            ).map { it to it.placement }
        val expected =
            listOf(
                SheetPlacement.Bottom,
                SheetPlacement.Bottom,
                SheetPlacement.Full,
                SheetPlacement.Side,
                SheetPlacement.Side,
                SheetPlacement.Full,
            )
        assertEquals(places.map { it.first }.zip(expected), places)
    }
}
