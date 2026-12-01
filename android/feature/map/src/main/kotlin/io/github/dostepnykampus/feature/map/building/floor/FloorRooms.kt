/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building.floor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.card.TextAction
import io.github.dostepnykampus.core.designsystem.expand.expandStateDescription
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.feature.map.R

private const val SHORT_ROWS = 2

private const val MAX_FULL_ROWS = 3

private const val TOGGLE = "toggle"

/**
 * „Sale piętra”: nagłówek i numery sal piętra [described] jako przyciski obrysowane w rzędach; numer daje [onShowRoom]
 * swoją salę. Gdy numery zajęłyby więcej niż trzy rzędy, widać dwa pierwsze, a pod nimi przycisk tekstowy ze strzałką w
 * dół i liczbą sal. Dotknięcie pokazuje resztę numerów i stawia fokus na pierwszym nowym, a pod ostatnim numerem staje
 * przycisk ze strzałką w górę, który wraca do dwóch rzędów. Napis przycisku mówi, co zrobi dotknięcie, a TalkBack czyta
 * też stan. Lista znika ze zwiniętym opisem piętra, więc po ponownym rozwinięciu ma dwa rzędy.
 *
 * Wymagania: US18.1, NFR-17, NFR-18, NFR-19, NFR-20
 */
@Composable
internal fun FloorRooms(described: FloorDescription, onShowRoom: (FloorRoom) -> Unit) {
    val rooms = described.rooms
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var firstNew by remember { mutableIntStateOf(-1) }
    val shown = remember { ShownCount() }
    val focus = remember { FocusRequester() }
    val showRoom by rememberUpdatedState(onShowRoom)
    LaunchedEffect(firstNew) { if (firstNew >= 0) withFrameMillis { focus.requestFocus() } }
    Column(modifier = Modifier.padding(top = Odstepy.s)) {
        Text(
            text = stringResource(R.string.karta_sale_pietra),
            modifier = Modifier.padding(bottom = Odstepy.s).semantics { heading() },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        RowsWithToggle(
            count = rooms.size,
            isShort = !isExpanded,
            shown = shown,
            number = { index ->
                val room = rooms[index]
                OutlinedAction(
                    onClick = { showRoom(room) },
                    modifier = if (index == firstNew) Modifier.firstNew(focus) else Modifier,
                    contentPadding = PaddingValues(horizontal = Odstepy.m),
                ) {
                    Text(room.number)
                }
            },
            toggle = {
                RoomsToggle(isExpanded = isExpanded, count = rooms.size) {
                    firstNew = if (isExpanded) -1 else shown.count
                    isExpanded = !isExpanded
                }
            },
        )
    }
}

@Composable
private fun RoomsToggle(isExpanded: Boolean, count: Int, onToggle: () -> Unit) {
    val state = expandStateDescription(isExpanded)
    TextAction(onClick = onToggle, modifier = Modifier.semantics { stateDescription = state }) {
        val label =
            if (isExpanded) {
                stringResource(R.string.karta_sale_mniej)
            } else {
                stringResource(R.string.karta_sale_wszystkie, count)
            }
        Text(text = label, modifier = Modifier.weight(1f, fill = false).padding(end = Odstepy.s))
        Icon(if (isExpanded) ChevronIcons.Up else ChevronIcons.Down, contentDescription = null)
    }
}

private fun Modifier.firstNew(focus: FocusRequester): Modifier =
    focusRequester(focus).focusProperties { canFocus = true }

/** Liczba numerów w pokazanych rzędach z ostatniego ułożenia. */
private class ShownCount {
    var count = 0
}

@Composable
private fun RowsWithToggle(
    count: Int,
    isShort: Boolean,
    shown: ShownCount,
    number: @Composable (Int) -> Unit,
    toggle: @Composable () -> Unit,
) {
    val numbers = remember(count, number) { List(count) { index -> @Composable { number(index) } } }
    SubcomposeLayout { constraints ->
        val gap = Odstepy.s.roundToPx()
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val loose = Constraints(maxWidth = width)
        val rows = RoomRows(maxWidth = width, gap = gap)
        var index = 0
        while (index < count && (!isShort || rows.size <= MAX_FULL_ROWS)) {
            rows.add(subcompose(index, numbers[index]).single().measure(loose))
            index++
        }
        val isLong = rows.size > MAX_FULL_ROWS
        val shownRows = if (isLong && isShort) rows.rows.take(SHORT_ROWS) else rows.rows
        shown.count = shownRows.sumOf { it.size }
        val button = if (isLong) subcompose(TOGGLE, toggle).single().measure(loose) else null
        placeRows(rows = shownRows, button = button, width = width, gap = gap)
    }
}

private fun MeasureScope.placeRows(
    rows: List<List<Placeable>>,
    button: Placeable?,
    width: Int,
    gap: Int,
): MeasureResult {
    val tops = rows.runningFold(0) { top, row -> top + row.maxOf(Placeable::height) + gap }
    val numbersHeight = (tops.last() - gap).coerceAtLeast(0)
    val buttonTop = if (button == null || rows.isEmpty()) numbersHeight else numbersHeight + gap
    return layout(width = width, height = buttonTop + (button?.height ?: 0)) {
        rows.forEachIndexed { row, placeables ->
            var left = 0
            placeables.forEach { placeable ->
                placeable.place(x = left, y = tops[row])
                left += placeable.width + gap
            }
        }
        button?.place(x = 0, y = buttonTop)
    }
}

/** Numery ułożone w rzędy o szerokości [maxWidth] z odstępem [gap], dokładane po jednym. */
private class RoomRows(private val maxWidth: Int, private val gap: Int) {
    /** Rzędy od góry. */
    val rows = mutableListOf<MutableList<Placeable>>()
    private var width = 0

    /** Liczba rzędów. */
    val size get() = rows.size

    /** Dokłada [placeable] do ostatniego rzędu albo zaczyna nim nowy rząd, gdy się nie mieści. */
    fun add(placeable: Placeable) {
        val row = rows.lastOrNull()
        if (row == null || width + gap + placeable.width > maxWidth) {
            rows += mutableListOf(placeable)
            width = placeable.width
        } else {
            row += placeable
            width += gap + placeable.width
        }
    }
}
