/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.ui.unit.IntSize
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Zasłona mapy po zmianie jej rozmiaru, np. po obrocie. Wymagania: N7, NFR-22 */
class ResizeCoverTest {
    /** Wiersz: pierwszy pomiar mapy przy starcie nie zakrywa jej; start ma własne przenikanie podkładu. */
    @Test
    fun skipsFirstSize() {
        val cover = ResizeCover()

        cover.resized(PORTRAIT)

        assertFalse(cover.isCovered, "zasłona przy pierwszym pomiarze")
    }

    /** Wiersz: obrót zakrywa mapę, a druga pełna klatka w nowym rozmiarze ją odsłania. */
    @Test
    fun coversUntilFullFrameInNewSize() {
        val cover = ResizeCover()
        cover.resized(PORTRAIT)

        cover.resized(LANDSCAPE)
        assertTrue(cover.isCovered, "brak zasłony po obrocie")
        cover.frame(isFull = false, viewSize = LANDSCAPE)
        assertTrue(cover.isCovered, "niepełna klatka odsłoniła mapę")
        cover.frame(isFull = true, viewSize = PORTRAIT)
        assertTrue(cover.isCovered, "klatka w starym rozmiarze odsłoniła mapę")
        cover.frame(isFull = true, viewSize = LANDSCAPE)
        assertTrue(cover.isCovered, "pierwsza pełna klatka ze starego bufora odsłoniła mapę")
        cover.frame(isFull = true, viewSize = LANDSCAPE)
        assertFalse(cover.isCovered, "druga pełna klatka nie odsłoniła mapy")
    }

    /** Wiersz: bez sieci pełnej klatki może nie być; limit czasu odsłania mapę. */
    @Test
    fun uncoversAfterTimeLimit() {
        val cover = ResizeCover()
        cover.resized(PORTRAIT)
        cover.resized(LANDSCAPE)

        cover.timeOut()

        assertFalse(cover.isCovered, "zasłona po limicie czasu")
    }

    /** Wiersz: ten sam rozmiar, np. po powrocie do ekranu, nie zakrywa mapy. */
    @Test
    fun ignoresSameSize() {
        val cover = ResizeCover()
        cover.resized(PORTRAIT)

        cover.resized(PORTRAIT)

        assertFalse(cover.isCovered, "zasłona bez zmiany rozmiaru")
    }

    private companion object {
        val PORTRAIT = IntSize(width = 1080, height = 2400)
        val LANDSCAPE = IntSize(width = 2400, height = 1080)
    }
}
