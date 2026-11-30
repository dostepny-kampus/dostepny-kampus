/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.barrier

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.overlay.SheetExits

/**
 * Arkusz bariery o identyfikatorze [id] po dotknięciu jej znaku na mapie V1. Budynek i nazwę wejścia
 * bierze z [catalog]. Bez [id] i wtedy, gdy bariery nie ma już wśród [barriers], np. przestała być przyjęta,
 * arkusza nie ma. Systemowe „Wstecz” przy otwartym arkuszu wywołuje [SheetExits.onBack].
 *
 * Wymagania: US1.5
 *
 * @param id identyfikator zgłoszenia dotkniętego znaku; `null` bez wybranej bariery
 * @param barriers bariery pokazane na mapie
 * @param catalog katalog budynków i wejść; `null` przed jego wczytaniem
 * @param exits „Zamknij”, „Wstecz” i wiersz budynku
 * @param modifier położenie arkusza na mapie
 * @param placement od dołu albo z boku mapy
 */
@Composable
internal fun ChosenBarrierSheet(
    id: String?,
    barriers: ShownBarriers,
    catalog: BuildingCatalog?,
    exits: SheetExits,
    modifier: Modifier = Modifier,
    placement: SheetPlacement = SheetPlacement.Bottom,
) {
    val chosen = id?.let { barriers.chosen(it, catalog) }
    BackHandler(enabled = chosen != null, onBack = exits.onBack)
    if (chosen != null) BarrierSheet(chosen = chosen, exits = exits, modifier = modifier, placement = placement)
}

private fun ShownBarriers.chosen(id: String, catalog: BuildingCatalog?): ChosenBarrier? {
    val buildings = catalog?.buildings.orEmpty()
    val entrances = catalog?.entrances.orEmpty()
    return barriers.firstOrNull { it.id == id }?.let { barrier ->
        ChosenBarrier(
            barrier = barrier,
            building = buildings.firstOrNull { it.symbol == barrier.buildingSymbol },
            entrance = entrances.firstOrNull { it.id == barrier.entranceId }?.name,
            isOnPath = barrier.id in onPath,
        )
    }
}
