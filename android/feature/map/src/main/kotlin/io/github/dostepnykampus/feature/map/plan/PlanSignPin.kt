/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.plan

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.campus.PLAN_SIGN_TITLES
import io.github.dostepnykampus.feature.map.campus.SelectedPlanSign
import io.github.dostepnykampus.feature.map.campus.ShownPlan

/**
 * Znak [id] z otwartym arkuszem, gdy stoi na widocznym piętrze planu; na innym piętrze pinezki nie ma.
 *
 * Wymagania: US16.1, NFR-21
 */
@Composable
internal fun ShownPlan?.chosenSign(id: String?): SelectedPlanSign? {
    val shown = this?.run { rooms[floor]?.rooms }.orEmpty()
    val room = shown.firstOrNull { room -> room.id == id }
    val title = room?.let { PLAN_SIGN_TITLES[it.category] }
    val label = title?.let { stringResource(it) }
    if (room == null || label == null) return null
    return SelectedPlanSign(id = room.id, location = room.labelPoint, label = label)
}

/**
 * Węzeł dla TalkBack: natywna mapa nie opisuje pinezki, więc czytany jest tekst „Zaznaczona winda: 2 piętro,
 * budynek A-1” dla znaku [chosen] na planie [plan].
 *
 * Wymagania: NFR-18, US16.1
 */
@Composable
internal fun PlanSignDescription(plan: ShownPlan, chosen: SelectedPlanSign) {
    val report = plan.signOf(chosen.id)?.report
    val format = report?.let { PLAN_SIGN_SELECTED[it.category] }
    if (report == null || format == null) return
    val text = stringResource(format, report.floorLabel.lowercaseFirst(), report.building)
    Spacer(Modifier.fillMaxSize().semantics { contentDescription = text })
}

private val PLAN_SIGN_SELECTED =
    mapOf(
        RoomCategory.ELEVATOR to R.string.mapa_zaznaczona_winda,
        RoomCategory.ACCESSIBLE_TOILET to R.string.mapa_zaznaczona_toaleta,
        RoomCategory.STAIRCASE to R.string.mapa_zaznaczone_schody,
    )
