/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.dostepnykampus.core.designsystem.Odstepy

/**
 * Grupy z [content] w kolumnach o szerokości co najmniej 20,5 em tekstu podstawowego, jak karty [CardGrid], ale razem
 * z resztą przewijanej treści, bez leniwego wczytywania. Pierwsza grupa stoi w pierwszej kolumnie, każda kolejna
 * w krótszej kolumnie, przy równej wysokości w lewej. Gdy mieści się jedna kolumna, grupy stoją jedna pod drugą.
 * Grupa bez treści nie zajmuje miejsca. Kolejność czytania to kolejność grup, także gdy kolumn jest kilka.
 *
 * Wymagania: NFR-51, NFR-19, NFR-22
 *
 * @param modifier wymiary układu; szerokość musi być ograniczona
 * @param spacing odstęp między grupami w kolumnie i między kolumnami
 * @param content grupy w kolejności czytania, każda przez [CardColumnsScope.group]
 */
@Composable
public fun CardColumns(modifier: Modifier = Modifier, spacing: Dp = Odstepy.s, content: CardColumnsScope.() -> Unit) {
    val groups = mutableListOf<@Composable () -> Unit>()
    object : CardColumnsScope {
        override fun group(content: @Composable () -> Unit) {
            groups += content
        }
    }.content()
    Layout(
        modifier = modifier,
        content = {
            groups.forEachIndexed { index, group ->
                Box(
                    Modifier.semantics {
                        isTraversalGroup = true
                        traversalIndex = index.toFloat()
                    },
                ) { group() }
            }
        },
    ) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val least = (ReadingText.toPx() * CARD_EMS).toInt()
        val count = ((constraints.maxWidth + gap) / (least + gap)).coerceAtLeast(1)
        val width = (constraints.maxWidth - gap * (count - 1)) / count
        val bottoms = IntArray(count)
        val placed =
            measurables.map { measurable ->
                val placeable = measurable.measure(Constraints.fixedWidth(width))
                val column = bottoms.indices.minBy { bottoms[it] }
                val top = bottoms[column]
                bottoms[column] = top + placeable.height + if (placeable.height > 0) gap else 0
                Placed(placeable = placeable, x = column * (width + gap), y = top)
            }
        val height = ((bottoms.maxOrNull() ?: 0) - gap).coerceAtLeast(0)
        layout(width = constraints.maxWidth, height = height) {
            placed.forEach { it.placeable.place(x = it.x, y = it.y) }
        }
    }
}

/**
 * Zbiór grup [CardColumns]. Wymagania: NFR-51
 */
public interface CardColumnsScope {
    /** Dodaje grupę [content] na koniec kolejności czytania. */
    public fun group(content: @Composable () -> Unit)
}

private data class Placed(val placeable: Placeable, val x: Int, val y: Int)
