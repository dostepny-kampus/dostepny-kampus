/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.room.FoundRoom
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.barrier.caption
import io.github.dostepnykampus.feature.map.camera.CameraTransition
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.MapSelection
import io.github.dostepnykampus.feature.map.campus.SelectedEntrance
import io.github.dostepnykampus.feature.map.campus.SelectedSign
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.selection
import io.github.dostepnykampus.feature.map.path.PathRemark
import io.github.dostepnykampus.feature.map.path.titleRes
import io.github.dostepnykampus.feature.map.plan.chosenSign
import io.github.dostepnykampus.feature.map.plan.roomAt
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.room.RoomView
import io.github.dostepnykampus.feature.map.room.markersOn

/**
 * Widok mapy V1 sceny [scene] po ruchu [move] z zaznaczeniem znaku z [sheet] (uwagi na ścieżce z [remarks])
 * i pinezką wybranego wejścia, z opisem wybranego punktu dla TalkBack. Dotknięcie budynków idzie do
 * [onBuildingClick] albo [onEmptyMap], znaku do arkusza znaku, a sali na planie do [onRoomClick]; spoczynek kamery
 * zapisuje widok w [state], [plan] i [rooms] i zgłasza [onCameraIdle].
 *
 * Wymagania: US1.1, US2, US2.1, US3.3, US16.1, US18.1, US1.4, NFR-18, NFR-19
 */
@Composable
internal fun CampusMapView.SceneMap(
    state: MapSceneState,
    scene: MapScene,
    move: CameraTransition,
    sheet: ScreenSheet,
    catalog: BuildingCatalog?,
    barriers: ShownBarriers,
    remarks: List<PathRemark>,
    plan: PlanLink,
    room: OpenRoom?,
    rooms: RoomView,
    motion: MapMotion?,
    onCameraIdle: () -> Unit,
    onBuildingClick: (String) -> Unit,
    onEmptyMap: () -> Unit,
    onRoomClick: (FoundRoom) -> Unit,
) {
    val pinned = sheet.signs.rememberPinnedEntrance(catalog, scene.selection.entrance)
    val remark = sheet.signs.chosenRemark(remarks)
    val mark = sheet.signs.overlay(base = scene.selection, plan = plan.shown, room = room, pin = pinned)
    Show(
        data = scene.data,
        selection = mark.copy(barrierCaption = barriers.caption(sheet.signs.barrierId), pathRemark = remark),
        move = move,
        inset = state.inset,
        frame = state.frame,
        motion = motion,
        onCameraIdle = { view ->
            onCameraIdle()
            plan.onView(view.also { state.keep(it) }.also(rooms::onIdle))
        },
        onBuildingsTouch = { state.taps.touch(it, onBuildingClick, onEmptyMap).also { sheet.signs.close() } },
        onSignTouch =
            sheet.signs.signTouch(room, state.taps::dismiss) {
                plan.shown?.roomAt(it)?.let(rooms.tapped(onRoomClick))
            },
        modifier = Modifier.fillMaxSize(),
    )
    ChosenPointDescription(entrance = pinned, plan = plan.shown, sign = mark.planSign)
}

@Composable
private fun SignSheetState.overlay(
    base: MapSelection,
    plan: ShownPlan?,
    room: OpenRoom?,
    pin: SelectedEntrance?,
): MapSelection {
    val card = room?.card
    val building = card?.run { found.building }
    val floor = plan?.takeIf { it.building == building }?.floor
    val markers = floor?.let { card?.markersOn(it) }.orEmpty()
    val sign = plan.chosenSign(planSignId)
    return base.copy(entrance = pin, barrier = barrierId, plan = plan, roomSteps = markers, planSign = sign)
}

@Composable
private fun SignSheetState.chosenRemark(remarks: List<PathRemark>): SelectedSign? {
    val remark = remarks.firstOrNull { it.id == remarkId } ?: return null
    return SelectedSign(id = remark.id, location = remark.location, label = stringResource(remark.titleRes()))
}

private fun SignSheetState.signTouch(
    room: OpenRoom?,
    dismiss: () -> Unit,
    onRoom: (String) -> Unit,
): (TouchSign, String) -> Unit =
    { sign, id ->
        when (sign) {
            TouchSign.ROOM -> {
                onRoom(id)
            }

            TouchSign.ROOM_STEP -> {
                val step = id.toIntOrNull()
                if (room != null && step != null) room.onStep(step)
            }

            TouchSign.BARRIER, TouchSign.ENTRANCE, TouchSign.PLAN, TouchSign.REMARK -> {
                room?.run { onClose() }
                open(sign, id)
                dismiss()
            }
        }
    }
