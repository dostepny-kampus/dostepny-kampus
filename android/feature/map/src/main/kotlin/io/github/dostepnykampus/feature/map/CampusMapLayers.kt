/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.github.dostepnykampus.core.model.room.FoundRoom
import io.github.dostepnykampus.feature.map.area.MapAreas
import io.github.dostepnykampus.feature.map.area.rememberNoticeHeight
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.entrance.EntranceActions
import io.github.dostepnykampus.feature.map.overlay.MapBesideSheet
import io.github.dostepnykampus.feature.map.overlay.UncoveredMap
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.room.RoomScene
import io.github.dostepnykampus.feature.map.room.RoomView
import io.github.dostepnykampus.feature.map.room.rememberRoomView
import io.github.dostepnykampus.feature.map.scene.MapSceneState
import io.github.dostepnykampus.feature.map.scene.rememberMapSceneState

/**
 * Mapa V1 z danych [ui]: składa scenę, otwarty znak i arkusze z boku, a układ mapy z nimi zostawia
 * [MapWithSheets]. Karta V2 z boku to [content]; `null` bez niej.
 *
 * Wymagania: NFR-51, NFR-53, US2.8
 */
@Composable
internal fun CampusMap(
    ui: CampusMapUiState,
    barriers: ShownBarriers,
    areas: MapAreas,
    top: Dp?,
    cameraTop: Dp,
    sheet: ScreenSheet,
    mapView: CampusMapView,
    motion: MapMotion?,
    plan: PlanLink,
    actions: MapActions,
    room: OpenRoom?,
    hidden: MapHidden,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null,
) {
    val isKeyboardOpen = rememberKeyboardOpenFlag()
    var free by remember { mutableStateOf(UncoveredMap()) }
    val scene =
        rememberCampusScene(
            ui = ui,
            areas = areas,
            sheet = sheet,
            free = free,
            top = cameraTop,
            room = hidden.room(room = room, plan = plan.shown, sign = sheet.signs.planSignId),
            isHidden = hidden.isUnderList,
        )
    val layers =
        mapLayers(
            ui = ui,
            scene = scene,
            sheet = sheet,
            areas = areas,
            barriers = barriers,
            plan = plan.shown,
            room = room.takeIf { hidden.isRoomOnMap(room) && !isKeyboardOpen },
            actions = actions,
            card = content,
            isKeyboardOpen = isKeyboardOpen,
        )
    Box(modifier) {
        MapWithSheets(
            ui = ui,
            layers = layers,
            areas = areas,
            top = top,
            sheet = sheet,
            mapView = mapView,
            motion = motion,
            plan = plan,
            room = room,
            hidden = hidden,
            actions = actions,
            barriers = barriers,
            onMapSize = { free = it },
        )
        sheet.link.FullPanel(areas = areas, catalog = ui.catalog, plan = plan.shown, state = layers.state)
    }
}

/**
 * Warstwy nad sceną [scene]: otwarty znak dla zasłon [barriers], planu [plan] i sali [room] z arkuszami znaków oraz
 * arkusz z boku mapy, czyli panel mapy z [sheet] albo, bez panelu, karta [card] lub arkusze znaków; [isKeyboardOpen]
 * przechodzi do warstw bez zmian.
 */
@Composable
private fun mapLayers(
    ui: CampusMapUiState,
    scene: Pair<MapSceneState, RoomView>,
    sheet: ScreenSheet,
    areas: MapAreas,
    barriers: ShownBarriers,
    plan: ShownPlan?,
    room: OpenRoom?,
    actions: MapActions,
    card: (@Composable () -> Unit)?,
    isKeyboardOpen: Boolean,
): MapLayers {
    val (state, rooms) = scene
    val open = ui.openSign(sheet = sheet, barriers = barriers, plan = plan, room = room)
    val sheets = signSheets(open = open, state = state, actions = actions)
    val panel = sheet.link.sheet(areas = areas, catalog = ui.catalog, plan = plan, state = state)
    val side = panel ?: open.beside(card = card, isChoosing = state.taps.choice.isNotEmpty(), signs = sheets)
    return MapLayers(
        state = state,
        rooms = rooms,
        open = open,
        sheets = sheets,
        side = side,
        isKeyboardOpen = isKeyboardOpen,
    )
}

private fun signSheets(open: OpenSign, state: MapSceneState, actions: MapActions): @Composable BoxScope.() -> Unit =
    { MapSheets(open = open, state = state, onBuilding = actions.onBuildingClick, entranceActions = actions.entrance) }

@Composable
private fun rememberKeyboardOpenFlag(): Boolean {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val isOpen by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    return isOpen
}

@Composable
private fun rememberCampusScene(
    ui: CampusMapUiState,
    areas: MapAreas,
    sheet: ScreenSheet,
    free: UncoveredMap,
    top: Dp,
    room: RoomScene,
    isHidden: Boolean,
): Pair<MapSceneState, RoomView> {
    val focus = sheet.layout.focus
    val size = free.size
    val width = with(LocalDensity.current) { size.width.toDp() }
    val view =
        rememberRoomView(scene = room, focus = focus, panel = sheet.panel, height = size.height)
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
            heldInset = view.heldInset,
            isHidden = isHidden,
        )
    SideEffect { state.shown?.run { view.onShown(view = move.camera, inset = inset) } }
    return state to view
}

/**
 * Stan mapy złożony w [CampusMap]: scena [state] z widokiem sali [rooms], otwarty znak [open] z arkuszami znaków
 * [sheets], arkusz z boku mapy [side] (`null` bez niego) i otwarta klawiatura ([isKeyboardOpen]).
 */
private data class MapLayers(
    val state: MapSceneState,
    val rooms: RoomView,
    val open: OpenSign,
    val sheets: @Composable BoxScope.() -> Unit,
    val side: (@Composable BoxScope.() -> Unit)?,
    val isKeyboardOpen: Boolean,
)

/**
 * Czynności mapy V1: dotknięcie budynku [onBuildingClick], pustej mapy [onEmptyMap], sali [onRoomClick]
 * i czynności arkusza wejścia [entrance].
 *
 * Wymagania: US2.1, US3.3
 */
internal data class MapActions(
    val onBuildingClick: (String) -> Unit,
    val onEmptyMap: () -> Unit,
    val onRoomClick: (FoundRoom) -> Unit,
    val entrance: EntranceActions,
)

@Composable
private fun MapWithSheets(
    ui: CampusMapUiState,
    layers: MapLayers,
    areas: MapAreas,
    top: Dp?,
    sheet: ScreenSheet,
    mapView: CampusMapView,
    motion: MapMotion?,
    plan: PlanLink,
    room: OpenRoom?,
    hidden: MapHidden,
    actions: MapActions,
    barriers: ShownBarriers,
    onMapSize: (UncoveredMap) -> Unit,
) {
    val frame = Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
    MapBesideSheet(
        side = layers.side,
        motion = motion,
        top = top,
        onMapSize = onMapSize,
        modifier = frame.coveredFor(isCovered = sheet.isFullOverMap || hidden.isUnderList),
        scene = {
            mapView.SceneMap(
                state = layers.state,
                open = layers.open,
                plan = plan,
                room = room,
                rooms = layers.rooms,
                motion = motion,
                onCameraIdle = areas::acknowledge,
                onBuildingClick = actions.onBuildingClick,
                onEmptyMap = actions.onEmptyMap,
                onRoomClick = actions.onRoomClick,
            )
        },
    ) {
        CampusMapPanels(
            state = layers.state,
            catalog = ui.catalog,
            areas = areas,
            top = top,
            sheet = sheet,
            isKeyboardOpen = layers.isKeyboardOpen,
            motion = motion,
            roomCover = layers.rooms.mapCover,
            plan = plan.copy(isHidden = hidden.isUnderList),
            panel = sheet.link,
            content = layers.sheets.takeUnless { layers.open.isSide } ?: {},
        )
        BarrierNodes(barriers = barriers, plan = plan.shown, signs = sheet.signs)
        PathSignNodes(paths = ui.pathSigns, signs = sheet.signs)
    }
}
