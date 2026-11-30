/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.layout.readableWidth
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.area.AreaOrder
import io.github.dostepnykampus.feature.map.area.buildingsWord
import io.github.dostepnykampus.feature.map.barrier.ChosenBarrier
import io.github.dostepnykampus.feature.map.barrier.KnownBarriers
import io.github.dostepnykampus.feature.map.barrier.ListedBarriers
import io.github.dostepnykampus.feature.map.campus.MapArea

/**
 * Lista budynków V1 podzielona nagłówkami terenów z liczbą budynków, np. „Wittigowo · 9”. W terenie budynki stoją w
 * kolejności katalogu, a wpisany symbol [query] zawęża listę; teren bez pasującego budynku nie ma nagłówka. Nagłówek
 * jest nagłówkiem dla TalkBack, który czyta „Wittigowo, 9 budynków”. Bez danych mapy lista nie ma nagłówków. Karta
 * budynku pokazuje jego bariery z [barriers] z nazwą wejścia z [catalog].
 *
 * Wymagania: US1.8, NFR-19, NFR-18, NFR-11, US2.5, US2.7
 *
 * @param catalog katalog budynków; `null`, dopóki się wczytuje
 * @param query tekst z pola symbolu
 * @param search wynik wyszukiwania z modelu widoku; lista pokazuje go tylko dla [query]
 * @param areas tereny w kolejności nagłówków
 * @param onBuildingClick symbol budynku wybranego na liście
 * @param modifier wymiary listy
 * @param barriers bariery ze zgłoszeń przyjętych; `null`, gdy telefon nie ma jeszcze danych o barierach, i wtedy karty
 *   nie mówią nic o barierach
 */
@Composable
internal fun BuildingList(
    catalog: BuildingCatalog?,
    query: String,
    search: BuildingSearch,
    areas: AreaOrder,
    onBuildingClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    barriers: KnownBarriers? = null,
) {
    val buildings = if (query.isBlank()) catalog?.buildings.orEmpty() else search.foundFor(query).orEmpty()
    val groups =
        remember(buildings, areas) {
            areas.areas.associateWith { area -> buildings.filter { it.symbol in area.symbols } }
        }
    val entrances = catalog?.entrances.orEmpty()
    val listed = remember(barriers, entrances) { barriers?.let { it.barriers.byBuilding(entrances) } }
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    val scroll = rememberSaveable(areas.areas.isEmpty(), saver = LazyListState.Saver) { LazyListState() }
    LazyColumn(
        modifier = modifier.readableWidth().fillMaxWidth().windowInsetsPadding(insets),
        state = scroll,
        contentPadding = PaddingValues(Odstepy.m),
        verticalArrangement = Arrangement.spacedBy(Odstepy.s),
    ) {
        items(buildings - groups.values.flatten().toSet(), key = Building::symbol) { building ->
            val shown = listed?.forBuilding(building.symbol)
            BuildingChoice(building, barriers = shown) { onBuildingClick(building.symbol) }
        }
        groups
            .filterValues { it.isNotEmpty() }
            .forEach { (area, inArea) ->
                item(key = AREA_KEY + area.name) { AreaHeading(area) }
                items(inArea, key = Building::symbol) { building ->
                    val shown = listed?.forBuilding(building.symbol)
                    BuildingChoice(building, barriers = shown) { onBuildingClick(building.symbol) }
                }
            }
    }
}

private const val AREA_KEY = "teren:"

private fun List<AcceptedBarrier>.byBuilding(entrances: List<Entrance>): Map<String?, List<ChosenBarrier>> {
    val names = entrances.associate { it.id to it.name }
    return groupBy({ it.buildingSymbol }) { ChosenBarrier(it, building = null, entrance = names[it.entranceId]) }
}

private fun Map<String?, List<ChosenBarrier>>.forBuilding(symbol: String): ListedBarriers =
    ListedBarriers(get(symbol).orEmpty())

@Composable
private fun AreaHeading(area: MapArea, modifier: Modifier = Modifier) {
    val count = area.symbols.size
    val buildings = stringResource(buildingsWord(count), count)
    val spoken = stringResource(R.string.mapa_teren_naglowek_opis, area.name, buildings)
    Text(
        text = stringResource(R.string.mapa_teren_naglowek, area.name, count),
        modifier =
            modifier.padding(top = Odstepy.s).semantics {
                heading()
                contentDescription = spoken
            },
        style = MaterialTheme.typography.titleMedium,
    )
}
