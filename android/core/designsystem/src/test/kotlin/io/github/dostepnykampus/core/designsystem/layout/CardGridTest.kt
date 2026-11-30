/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lista kart w kolumnach: telefon w poziomie (720 dp bez paska nawigacji z boku), duża czcionka i telefon w pionie.
 *
 * Wymagania: NFR-51, NFR-22, NFR-19
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w720dp-h360dp")
class CardGridTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(vararg heights: Int) {
        compose.setContent {
            CardGrid {
                cardSection(key = "sekcja") { Box(Modifier.fillMaxWidth().height(24.dp).testTag("sekcja")) }
                heights.forEachIndexed { index, height ->
                    item(key = index) { Box(Modifier.fillMaxWidth().height(height.dp).testTag("karta$index")) }
                }
            }
        }
    }

    private fun card(index: Int): DpRect = compose.onNodeWithTag("karta$index").getUnclippedBoundsInRoot()

    /** Telefon w poziomie przy zwykłej czcionce: dwie kolumny, druga karta obok pierwszej. */
    @Test
    fun placesCardsSideBySide() {
        show(100, 100)
        assertTrue("druga karta obok pierwszej", card(1).left >= card(0).right)
        assertEquals("ten sam wiersz", card(0).top.value, card(1).top.value, 1f)
    }

    /** Obok wysokiej karty krótsze stoją jedna pod drugą w tej samej kolumnie. */
    @Test
    fun fillsShorterColumn() {
        show(300, 80, 80)
        assertEquals("trzecia karta w kolumnie drugiej", card(1).left.value, card(2).left.value, 1f)
        assertTrue("trzecia karta pod drugą", card(2).top >= card(1).bottom)
    }

    /** Nagłówek sekcji ma całą szerokość listy bez wcięć. */
    @Test
    fun spansSectionAcrossColumns() {
        show(100, 100)
        val section = compose.onNodeWithTag("sekcja").getUnclippedBoundsInRoot()
        assertEquals("szerokość nagłówka", 688f, (section.right - section.left).value, 1f)
    }

    /** Czcionka 200%: kolumna rośnie z tekstem, więc karty stoją jedna pod drugą. */
    @Test
    @Config(fontScale = 2f)
    fun stacksCardsAtLargeFont() {
        show(100, 100)
        assertEquals("ta sama kolumna", card(0).left.value, card(1).left.value, 1f)
        assertTrue("druga karta pod pierwszą", card(1).top >= card(0).bottom)
    }

    /** Telefon w pionie: jedna kolumna na całą szerokość. */
    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun stacksCardsOnNarrowWindow() {
        show(100, 100)
        assertEquals("szerokość karty", 328f, (card(0).right - card(0).left).value, 1f)
        assertTrue("druga karta pod pierwszą", card(1).top >= card(0).bottom)
    }
}
