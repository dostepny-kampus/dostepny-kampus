/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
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
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.campus.PlanRenderState
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.entrance.EntranceActions
import io.github.dostepnykampus.feature.map.overlay.MapBesideSheet
import io.github.dostepnykampus.feature.map.overlay.UncoveredMap
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.scene.MapSceneState

/**
 * Warstwa mapy V1: mapa ze sceną [ui], arkusz z boku (karta [content], arkusz znaku albo panel), przyciski mapy pod
 * nagłówkiem wysokim na [top] i węzły TalkBack barier i znaków ścieżek. Kamera dostaje górę zasłoniętą na
 * [cameraTop]; `null` wstrzymuje ją do zmierzenia nagłówka.
 *
 * Wymagania: US1, US2.8, NFR-51, NFR-53, N9
 */
@Composable
internal fun CampusMap(
    ui: CampusMapUiState,
    barriers: ShownBarriers,
    areas: MapAreas,
    top: Dp?,
    cameraTop: Dp?,
    sheet: ScreenSheet,
    mapView: CampusMapView,
    motion: MapMotion?,
    plan: PlanLink,
    onBuildingClick: (String) -> Unit,
    onEmptyMap: () -> Unit,
    onRoomClick: (FoundRoom) -> Unit,
    entrance: EntranceActions,
    room: OpenRoom?,
    hidden: MapHidden,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null,
) {
    val isKeyboardOpen = rememberKeyboardOpenFlag()
    val frame = Modifier.fillMaxSize()
    val planRender = remember(mapView) { if (mapView.hasPlanFrameObserver) PlanRenderState() else null }
    var free by remember { mutableStateOf(UncoveredMap()) }
    val shownRoom = room.takeIf { hidden.isRoomOnMap(room) && !isKeyboardOpen }
    val open = ui.openSign(sheet = sheet, barriers = barriers, plan = plan.shown, room = shownRoom)
    val (state, rooms) =
        rememberCampusScene(
            ui = ui,
            areas = areas,
            open = open,
            free = free,
            top = cameraTop,
            room = hidden.room(room = room, plan = plan.shown, sign = sheet.signs.planSignId),
            isHidden = hidden.isUnderList,
        )
    val sheets = signSheets(open = open, state = state, onBuilding = onBuildingClick, entrance = entrance)
    val panelSheet = sheet.link.sheet(areas = areas, catalog = ui.catalog, plan = plan.shown, state = state)
    val beside = panelSheet ?: open.beside(card = content, isChoosing = state.taps.choice.isNotEmpty(), signs = sheets)
    Box(modifier) {
        MapBesideSheet(
            side = beside,
            motion = motion,
            top = top,
            onMapSize = { free = it },
            modifier = frame.coveredFor(isCovered = sheet.isFullOverMap || hidden.isUnderList),
            scene = {
                mapView.SceneMap(
                    state = state,
                    open = open,
                    plan = plan,
                    room = room,
                    rooms = rooms,
                    motion = motion,
                    onCameraIdle = areas::acknowledge,
                    onBuildingClick = onBuildingClick,
                    onEmptyMap = onEmptyMap,
                    onRoomClick = onRoomClick,
                    planRender = planRender,
                )
            },
        ) {
            CampusMapPanels(
                state = state,
                catalog = ui.catalog,
                areas = areas,
                top = top,
                sheet = sheet,
                isKeyboardOpen = isKeyboardOpen,
                motion = motion,
                roomCover = rooms.mapCover,
                plan = plan.copy(
                    isHidden = hidden.isUnderList,
                    isWaitingForFrame = plan.shown?.let { planRender?.isPending(it) } == true,
                ),
                panel = sheet.link,
                content = sheets.takeUnless { open.isSide } ?: {},
            )
            BarrierNodes(barriers = barriers, plan = plan.shown, signs = sheet.signs)
            PathSignNodes(paths = ui.pathSigns, signs = sheet.signs)
        }
        sheet.link.FullPanel(areas = areas, catalog = ui.catalog, plan = plan.shown, state = state)
    }
}

private fun signSheets(
    open: OpenSign,
    state: MapSceneState,
    onBuilding: (String) -> Unit,
    entrance: EntranceActions,
): @Composable BoxScope.() -> Unit =
    { MapSheets(open = open, state = state, onBuilding = onBuilding, entranceActions = entrance) }

/**
 * Plan piętra [shown] przy mapie: [onView] dostaje widok kamery, [onFloor] piętro z kolumny, a [onHide] zejście
 * mapy z ekranu albo pod listę budynków ([isHidden]). [isWaitingForFrame] oznacza, że widok jeszcze nie zgłosił
 * klatki z pomieszczeniami.
 */
internal data class PlanLink(
    val shown: ShownPlan?,
    val onView: (MapCamera) -> Unit,
    val onFloor: (String, String) -> Unit,
    val onHide: () -> Unit,
    val isHidden: Boolean = false,
    val isWaitingForFrame: Boolean = false,
)

@Composable
private fun rememberKeyboardOpenFlag(): Boolean {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val isOpen by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    return isOpen
}
