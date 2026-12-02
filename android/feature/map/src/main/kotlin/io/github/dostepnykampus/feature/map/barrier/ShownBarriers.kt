/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.barrier

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.designsystem.marking.nameRes
import io.github.dostepnykampus.core.map.overlay.SignNames
import io.github.dostepnykampus.core.map.overlay.SignNode
import io.github.dostepnykampus.core.map.overlay.SignNodes
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.campus.isUnknownOnPlan

/**
 * Bariery, których znaki mapa pokazuje, w klasie stabilnej dla Compose.
 *
 * @property barriers bariery ze znakami na mapie
 * @property onPath identyfikatory barier należących do odcinka ścieżki dostosowanej
 */
@Immutable
internal data class ShownBarriers(val barriers: List<AcceptedBarrier>, val onPath: Set<String> = emptySet())

/**
 * Węzły [SignNodes] dla TalkBack: każda bariera z [barriers] ma nazwę, np.
 * „Blokada: schody przy wejściu, budynek A-1”. Gdy pokazany jest plan budynku [planBuilding], bariera tego budynku
 * bez piętra dostaje dopisek „piętro nieznane”. Węzły nie leżą w punktach znaków i nic nie rysują. Czynność węzła
 * otwiera arkusz bariery przez [onOpen] z identyfikatorem bariery, jak dotknięcie znaku.
 *
 * Wymagania: NFR-18, NFR-19, US16.1, BR-14, US1.5
 */
@Composable
internal fun BarrierDescriptions(
    barriers: ShownBarriers,
    modifier: Modifier = Modifier,
    planBuilding: String? = null,
    selected: String? = null,
    onOpen: (String) -> Unit = {},
) {
    val nodes =
        barriers.barriers.map {
            SignNode(id = it.id, text = barrierName(it, planBuilding, isSelected = it.id == selected))
        }
    SignNodes(names = SignNames(nodes = nodes), modifier = modifier, onOpen = onOpen)
}

@Composable
private fun barrierName(barrier: AcceptedBarrier, planBuilding: String?, isSelected: Boolean): String {
    val severity = stringResource(barrier.severity.nameRes())
    val type = barrier.type?.run { stringResource(nameRes()).replaceFirstChar(Char::lowercaseChar) }
    val what =
        when {
            isSelected && type != null -> stringResource(R.string.mapa_zaznaczona_bariera_typ, severity, type)
            isSelected -> stringResource(R.string.mapa_zaznaczona_bariera, severity)
            type != null -> stringResource(R.string.mapa_bariera_typ, severity, type)
            else -> severity
        }
    val symbol = barrier.buildingSymbol
    val place =
        if (symbol == null) {
            stringResource(R.string.mapa_bariera_poza_budynkiem, what)
        } else {
            stringResource(R.string.mapa_bariera_w_budynku, what, symbol)
        }
    val isUnknownFloorOnPlan =
        planBuilding != null && symbol == planBuilding && barrier.floor.isUnknownOnPlan
    return if (isUnknownFloorOnPlan) {
        stringResource(R.string.mapa_bariera_pietro_nieznane, place)
    } else {
        place
    }
}

/** Podpis bariery [id] z jej typem, jeśli bariera jest wśród [this]. */
@Composable
internal fun ShownBarriers.caption(id: String?): String? =
    barriers.firstOrNull { it.id == id }?.let {
        stringResource(it.type?.nameRes() ?: R.string.mapa_bariera_bez_typu)
    }
