/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasureScope
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy

private const val FOOTER_SLOT = 3

/**
 * Układa przełącznik terenu, piętra i sterowanie mapą we wspólnym obszarze. Gdy [reserveFooter], dół zostawia
 * na podpis i legendę. Piętra dostają co najmniej swoją najmniejszą wysokość własną, także kosztem tego dołu;
 * wtedy [footer] z podpisem stoi na prawo od pięter, nie pod nimi.
 *
 * Wymagania: NFR-20, NFR-37, NFR-53, US1.7, US16.1
 */
@Composable
public fun MapControlsLayout(
    mapControls: @Composable () -> Unit,
    areaSwitch: @Composable () -> Unit,
    floorColumn: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    reserveFooter: Boolean = true,
    footer: @Composable () -> Unit = {},
) {
    Layout(
        contents = listOf(mapControls, areaSwitch, floorColumn, footer),
        modifier = modifier,
    ) { slots, bounds ->
        val (buttons, area, floors) = slots
        val bottom = slots[FOOTER_SLOT]
        val loose = bounds.copy(minWidth = 0, minHeight = 0)
        val footerHeight = if (reserveFooter) (CeleDotyku.minimum + Odstepy.s).roundToPx() else 0
        val contentHeight = (loose.maxHeight - footerHeight).coerceAtLeast(0)
        val switch = area.singleOrNull()?.measure(loose.copy(maxHeight = contentHeight))
        val floorsTop = switch?.height ?: 0
        val floorsHeight = (contentHeight - floorsTop).coerceAtLeast(0)
        val floorPicker =
            floors.singleOrNull()?.run {
                measure(loose.copy(maxHeight = floorsHeight.coerceAtLeast(minIntrinsicHeight(loose.maxWidth))))
            }
        val controls = buttons.singleOrNull()?.measure(loose)
        val isFloorsOverFooter = floorPicker != null && floorsTop + floorPicker.height > contentHeight
        val footerStart = if (isFloorsOverFooter) floorPicker.width + Odstepy.s.roundToPx() else 0
        val notesWidth = (loose.maxWidth - footerStart).coerceAtLeast(0)
        val notes = bottom.singleOrNull()?.measure(loose.copy(maxWidth = notesWidth))
        layout(width = bounds.maxWidth, height = bounds.maxHeight) {
            if (controls != null) {
                val start = bounds.maxWidth - controls.width
                val endOfSwitch = (switch?.width ?: 0) - Odstepy.s.roundToPx()
                val top = controlsTop(start = start, switchEnd = endOfSwitch, switchBottom = floorsTop)
                if (reserveFooter || top + controls.height <= bounds.maxHeight) {
                    controls.placeRelative(x = start, y = top)
                }
            }
            switch?.placeRelative(x = 0, y = 0)
            floorPicker?.placeRelative(x = 0, y = floorsTop)
            notes?.placeRelative(x = footerStart, y = bounds.maxHeight - notes.height)
        }
    }
}

private fun MeasureScope.controlsTop(start: Int, switchEnd: Int, switchBottom: Int): Int {
    val inset = Odstepy.s.roundToPx()
    val cell = CeleDotyku.minimum.roundToPx()
    val emptyCell = if (switchBottom <= inset + cell) cell else 0
    return if (switchEnd <= start + inset + emptyCell) 0 else switchBottom
}
