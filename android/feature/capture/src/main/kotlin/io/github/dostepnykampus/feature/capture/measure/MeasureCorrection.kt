/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.layout.currentWindowLayout
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.feature.capture.R

private val SURFACE_HEIGHT = 240.dp
private const val SHORT_SURFACE_SHARE = 0.6f

private enum class CorrectionSurface(val label: Int) {
    PLAN(R.string.pomiar_plan_pietra),
    MAP(R.string.pomiar_mapa),
}

/**
 * Korekta punktu bariery po pomiarze. W budynku z planem pięter stoi przełącznik między planem piętra a [content],
 * domyślnie plan; w innym budynku i poza budynkiem jest tylko [content]. Pobiera piętra potwierdzonego budynku.
 *
 * @param state zakończony pomiar
 * @param plans plany pięter
 * @param onCorrection symbol budynku, wybrane piętro i nowe położenie punktu albo `null` przy samej zmianie piętra
 * @param content mapa korekty z tym samym punktem
 *
 * Wymagania: US6.3, US6.4, NFR-21
 */
@Composable
internal fun MeasureCorrection(
    state: MeasureUiState.Finished,
    plans: FloorPlans,
    onCorrection: (String, String, GeoPoint?) -> Unit,
    content: @Composable () -> Unit,
) {
    val symbol = (state.place as? PlaceChoice.Chosen)?.run { building.symbol }
    val floors by produceState<FloorList?>(initialValue = null, key1 = symbol, key2 = plans) {
        value = symbol?.let { plans.floors(it) ?: plans.downloaded(it) }
    }
    var surface by rememberSaveable(symbol) { mutableStateOf(CorrectionSurface.PLAN) }
    val available = floors?.takeIf { symbol != null && it.floors.isNotEmpty() }
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        if (available != null) SurfaceSwitch(selected = surface, onSelect = { surface = it })
        if (symbol != null && available != null && surface == CorrectionSurface.PLAN) {
            FloorPlanCorrection(
                symbol = symbol,
                floors = available,
                state = state,
                plans = plans,
                onCorrection = onCorrection,
            )
        } else {
            content()
        }
    }
}

@Composable
private fun SurfaceSwitch(selected: CorrectionSurface, onSelect: (CorrectionSurface) -> Unit) {
    val surfaces = CorrectionSurface.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        surfaces.forEachIndexed { index, surface ->
            SegmentedButton(
                selected = surface == selected,
                onClick = { onSelect(surface) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = surfaces.size),
            ) {
                Text(stringResource(surface.label))
            }
        }
    }
}

/** Wysokość planu i mapy korekty: w niskim oknie najwyżej 60% wysokości okna. Wymagania: NFR-22, NFR-53 */
@Composable
@ReadOnlyComposable
internal fun correctionHeight(): Dp {
    val window = currentWindowLayout()
    return if (window.fit.isShortWindow) {
        (window.height * SHORT_SURFACE_SHARE).coerceAtMost(SURFACE_HEIGHT)
    } else {
        SURFACE_HEIGHT
    }
}

private suspend fun FloorPlans.downloaded(symbol: String): FloorList? {
    download(symbol)
    return floors(symbol)
}
