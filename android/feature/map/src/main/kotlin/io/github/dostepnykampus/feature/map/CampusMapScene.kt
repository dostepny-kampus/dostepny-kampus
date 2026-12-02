/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.feature.map.area.MapAreas
import io.github.dostepnykampus.feature.map.area.rememberNoticeHeight
import io.github.dostepnykampus.feature.map.camera.rememberShownCamera
import io.github.dostepnykampus.feature.map.overlay.UncoveredMap
import io.github.dostepnykampus.feature.map.room.RoomScene
import io.github.dostepnykampus.feature.map.room.RoomView
import io.github.dostepnykampus.feature.map.room.rememberRoomView
import io.github.dostepnykampus.feature.map.scene.MapSceneState
import io.github.dostepnykampus.feature.map.scene.rememberMapSceneState

/**
 * Wejście sceny mapy z ekranu: stan [ui], otwarty arkusz [open], wolna część mapy [free], góra zasłonięta nagłówkiem
 * [top] i karta sali [room] przełożone na stan sceny z ruchem kamery oraz widok karty sali.
 *
 * Wymagania: US2.8, US18.1, NFR-56
 */
@Composable
internal fun rememberCampusScene(
    ui: CampusMapUiState,
    areas: MapAreas,
    open: OpenSign,
    free: UncoveredMap,
    top: Dp?,
    room: RoomScene,
    isHidden: Boolean,
): Pair<MapSceneState, RoomView> {
    val sheet = open.sheet
    val focus = sheet.layout.focus
    val size = free.size
    val width = with(LocalDensity.current) { size.width.toDp() }
    val signPoint = sheet.rememberSignReveal(ui = ui, barriers = open.barriers, plan = open.plan)
    val scene = room.copy(signPoint = signPoint, width = size.width)
    val last = rememberShownCamera()
    val view = rememberRoomView(shown = last, scene = scene, focus = focus, panel = sheet.panel, height = size.height)
    val state =
        rememberMapSceneState(
            layers = ui.mapData,
            catalog = ui.catalog,
            focus = focus,
            area = areas.chosenName,
            cover = sheet.layout.padding.calculateBottomPadding(),
            size = size,
            top = top,
            end = free.end,
            notice = rememberNoticeHeight(shift = areas.selectionNotice, width = width),
            sheet = view.cover,
            roomCamera = view.roomCamera,
            signCamera = view.signCamera,
            isRoomJump = view.isJump,
            isRoomReveal = view.isReveal,
            heldInset = view.heldInset,
            isHidden = isHidden,
            isUnderCard = sheet.layout.isOverMapBottomOrBeside(end = free.end),
            last = last,
        )
    return state to view
}

private fun CardLayout.isOverMapBottomOrBeside(end: Int): Boolean =
    padding.calculateBottomPadding() > 0.dp || (isBeside && focus != null && end > 0)
