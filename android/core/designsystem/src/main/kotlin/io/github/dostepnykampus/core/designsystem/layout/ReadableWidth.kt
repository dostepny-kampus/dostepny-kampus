/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

internal val ReadingText = 16.sp

private const val READING_EMS = 35

/**
 * Ogranicza mierzoną treść do 35 em tekstu podstawowego (16 sp, około 70 znaków w wierszu) przy dostępnej szerokości
 * od 600 dp i umieszcza ją pośrodku; przy zwykłej czcionce to 560 dp, a z większą czcionką kolumna rośnie razem
 * z tekstem. W węższym albo nieograniczonym oknie zachowuje jego ograniczenia. Wstaw przed modyfikatorami
 * wypełniającymi szerokość.
 *
 * Wymagania: NFR-51
 */
public fun Modifier.readableWidth(): Modifier =
    layout { measurable, constraints ->
        val column =
            if (constraints.hasBoundedWidth && constraints.maxWidth >= WideWindowWidth.roundToPx()) {
                (ReadingText.toPx() * READING_EMS).roundToInt().coerceAtMost(constraints.maxWidth)
            } else {
                constraints.maxWidth
            }
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = constraints.minWidth.coerceAtMost(column), maxWidth = column),
            )
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeable.width
        layout(width = width, height = placeable.height) {
            placeable.placeRelative(x = (width - placeable.width) / 2, y = 0)
        }
    }

/**
 * Ogranicza mierzoną treść do 35 em tekstu podstawowego i zostawia ją przy początku wiersza: komunikat w ramce
 * na całą szerokość okna ma długość wiersza kolumny czytania. W węższym oknie zachowuje jego ograniczenia.
 *
 * Wymagania: NFR-51
 */
internal fun Modifier.readingLineWidth(): Modifier =
    layout { measurable, constraints ->
        val line = (ReadingText.toPx() * READING_EMS).roundToInt()
        val max = if (constraints.hasBoundedWidth) constraints.maxWidth.coerceAtMost(line) else line
        val placeable =
            measurable.measure(constraints.copy(minWidth = constraints.minWidth.coerceAtMost(max), maxWidth = max))
        val width = constraints.constrainWidth(placeable.width)
        layout(width = width, height = constraints.constrainHeight(placeable.height)) {
            placeable.placeRelative(x = 0, y = 0)
        }
    }
