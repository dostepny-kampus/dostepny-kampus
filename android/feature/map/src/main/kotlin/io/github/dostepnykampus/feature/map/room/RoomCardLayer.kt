/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.room

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.entrance.EntranceActions
import io.github.dostepnykampus.feature.map.entrance.EntranceSheet
import io.github.dostepnykampus.feature.map.entrance.ShownEntrance
import io.github.dostepnykampus.feature.map.overlay.SheetBack
import io.github.dostepnykampus.feature.map.overlay.SheetExits
import io.github.dostepnykampus.feature.map.plan.PlanReport
import io.github.dostepnykampus.feature.map.plan.PlanSign
import io.github.dostepnykampus.feature.map.plan.PlanSignSheet

/** Szczegóły dostępne z kroku karty sali. Wymagania: US18.2 */
internal enum class RoomStepDetail(val title: Int) {
    ENTRANCE(R.string.mapa_sala_szczegoly_wejscia),
    LIFT(R.string.mapa_sala_szczegoly_windy),
}

/** Dane arkuszy drogi i ich przejścia. Wymagania: US18.2 */
internal data class RoomSheetSources(
    val onBuilding: (String) -> Unit,
    val barriers: ShownBarriers,
    val actions: EntranceActions,
)

/**
 * Karta [room] albo otwarte z niej szczegóły kroku, z powrotem do tego kroku, pokazane sposobem [placement], a z
 * [onShowMap] na cały ekran.
 *
 * Wymagania: US18.2, NFR-22
 */
@Composable
internal fun RoomCardLayer(
    room: OpenRoom,
    sources: RoomSheetSources,
    modifier: Modifier = Modifier,
    placement: SheetPlacement = SheetPlacement.Bottom,
    onShowMap: (() -> Unit)? = null,
) {
    val (onBuilding, barriers, actions) = sources
    val shown = if (onShowMap != null) SheetPlacement.Full else placement
    val card = room.card
    var detail by rememberSaveable(card.found.building, card.found.room.id) { mutableStateOf<RoomStepDetail?>(null) }
    val number =
        card.found.room.number
            .orEmpty()
    val label = stringResource(R.string.mapa_sala, number)
    val back = SheetBack(label = label, spoken = stringResource(R.string.mapa_sala_wroc, number))
    val exits = SheetExits(onClose = { detail = null }, onBuilding = onBuilding, back = back)
    val way = card.way as? RoomWay.Steps
    val shownDetail = detail
    if (way != null && shownDetail != null) {
        when (shownDetail) {
            RoomStepDetail.ENTRANCE -> {
                RoomEntranceDetails(
                    way = way,
                    barriers = barriers,
                    exits = exits,
                    actions = actions,
                    modifier = modifier,
                    placement = shown,
                )
            }

            RoomStepDetail.LIFT -> {
                way.liftSign(card.found.building)?.let { sign ->
                    PlanSignSheet(
                        sign = sign,
                        exits = exits,
                        modifier = modifier,
                        onReport = actions.onPlanReport,
                        placement = shown,
                    )
                }
            }
        }
    } else {
        RoomCardSheet(
            room = room,
            onBuilding = onBuilding,
            modifier = modifier,
            onShowMap = onShowMap,
            onDetails = { detail = it },
            placement = shown,
        )
    }
}

@Composable
private fun RoomEntranceDetails(
    way: RoomWay.Steps,
    barriers: ShownBarriers,
    exits: SheetExits,
    actions: EntranceActions,
    placement: SheetPlacement,
    modifier: Modifier = Modifier,
) {
    val entrance = way.entrance
    DisposableEffect(entrance) {
        actions.onShow(entrance)
        onDispose {}
    }
    BackHandler(onBack = exits.onBack)
    val shown =
        ShownEntrance(
            entrance = entrance,
            isRecommended = true,
            barriers = barriers.barriers.filter { it.entranceId == entrance.id },
            lift = actions.lift?.takeIf { it.entranceId == entrance.id },
        )
    EntranceSheet(shown = shown, exits = exits, actions = actions, modifier = modifier, placement = placement)
}

private fun RoomWay.Steps.liftSign(building: String): PlanSign? {
    val step = lift ?: return null
    val report =
        PlanReport(
            category = step.room.category,
            building = building,
            floorId = entranceFloor.id,
            floorLabel = entranceFloor.label,
            point = step.room.labelPoint,
        )
    return PlanSign(
        title = R.string.karta_winda,
        building = building,
        floor = entranceFloor.label,
        liftFloors = step.stops,
        report = report,
    )
}
