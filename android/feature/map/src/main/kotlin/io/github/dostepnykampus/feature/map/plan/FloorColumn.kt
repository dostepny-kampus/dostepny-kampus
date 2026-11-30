/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.plan

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.map.FloorOption
import io.github.dostepnykampus.core.designsystem.map.FloorOptions
import io.github.dostepnykampus.core.designsystem.map.FloorPicker
import io.github.dostepnykampus.core.designsystem.map.FloorPickerLayout
import io.github.dostepnykampus.feature.map.campus.ShownPlan

/**
 * Piętra planu [plan] do kolumny pięter: najwyższe u góry, w kółku numer piętra (0 to parter), a TalkBack czyta
 * etykietę z danych, np. „Piwnica” albo „2 piętro”.
 *
 * Wymagania: US16.1, NFR-18
 */
internal fun floorOptions(plan: ShownPlan): FloorOptions =
    FloorOptions(plan.floors.reversed().map { FloorOption(key = it.id, label = it.label, short = "${it.order}") })

/**
 * Kolumna pięter planu [plan] przy lewej krawędzi mapy, najwyżej na resztę wysokości kolumny. Szerokość kolumny
 * z marginesem idzie do [onWidth] w pikselach; bez planu kolumny nie widać, a [onWidth] dostaje szerokość kolumny
 * bez pięter. Wybór piętra idzie do [onChoose] z symbolem budynku i identyfikatorem piętra.
 *
 * Wymagania: US16.1, NFR-17, NFR-18, NFR-20
 */
@Composable
internal fun ColumnScope.FloorColumn(
    plan: ShownPlan?,
    onChoose: (String, String) -> Unit,
    onWidth: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measured = Modifier.onSizeChanged { onWidth(it.width) }
    if (plan != null) {
        FloorPicker(
            options = floorOptions(plan),
            selectedKey = plan.floor,
            onSelect = { onChoose(plan.building, it.key) },
            layout = FloorPickerLayout.COLUMN,
            modifier = modifier.weight(weight = 1f, fill = false).then(measured).padding(ColumnMargin),
        )
    } else {
        FloorPicker(
            options = FloorOptions(emptyList()),
            selectedKey = null,
            onSelect = {},
            layout = FloorPickerLayout.COLUMN,
            modifier =
                modifier
                    .unplaced()
                    .then(measured)
                    .clearAndSetSemantics {}
                    .padding(ColumnMargin),
        )
    }
}

private fun Modifier.unplaced(): Modifier =
    layout { measurable, constraints ->
        measurable.measure(constraints)
        layout(width = 0, height = 0) {}
    }

private val ColumnMargin = Odstepy.s
