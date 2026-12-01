/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.campus.SelectedEntrance
import io.github.dostepnykampus.feature.map.campus.SelectedSign
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.selectedEntrance
import io.github.dostepnykampus.feature.map.overlay.spokenEntranceTitle
import io.github.dostepnykampus.feature.map.plan.PlanSignDescription

/**
 * Wejście z pinezką i podpisem: wejście z otwartym arkuszem z [catalog], a gdy to wejście z trasy, to [chosen].
 * `null` bez otwartego arkusza wejścia, więc zamknięcie arkusza usuwa pinezkę.
 *
 * Wymagania: US3.3, NFR-53
 */
@Composable
internal fun SignSheetState.rememberPinnedEntrance(
    catalog: BuildingCatalog?,
    chosen: SelectedEntrance?,
): SelectedEntrance? {
    val unnamed = stringResource(R.string.karta_bez_nazwy)
    val openId = entranceId
    val pinned =
        remember(catalog, openId, chosen, unnamed) {
            when {
                openId == null -> null
                chosen?.id == openId -> chosen
                else -> catalog?.pinned(id = openId, unnamed = unnamed)
            }
        }
    return pinned
}

private fun BuildingCatalog.pinned(id: String, unnamed: String): SelectedEntrance? =
    entrances.firstOrNull { it.id == id }?.let { found ->
        selectedEntrance(catalog = this, id = id, buildingSymbol = found.buildingSymbol, unnamed = unnamed)
    }

/**
 * Węzeł dla TalkBack: natywna mapa nie opisuje pinezki, więc czytany jest tekst „Zaznaczone wejście: »nazwa«,
 * budynek X” dla [chosen], z budynkiem ekranu; cudzysłów tylko przy nazwie z danych.
 *
 * Wymagania: NFR-18
 */
@Composable
internal fun EntranceDescription(chosen: SelectedEntrance) {
    val label = spokenEntranceTitle(chosen.label, isFromData = chosen.isLabelFromData)
    val text = stringResource(R.string.mapa_zaznaczone_wejscie, label, chosen.buildingSymbol)
    Spacer(Modifier.fillMaxSize().semantics { contentDescription = text })
}

/**
 * Węzły TalkBack zaznaczonych punktów: wejścia [entrance] i znaku [sign] na planie [plan]; bez zaznaczenia nic.
 *
 * Wymagania: NFR-18
 */
@Composable
internal fun ChosenPointDescription(entrance: SelectedEntrance?, plan: ShownPlan?, sign: SelectedSign?) {
    Box(Modifier.fillMaxSize()) {
        if (entrance != null) EntranceDescription(entrance)
        if (plan != null && sign != null) PlanSignDescription(plan, sign)
    }
}
