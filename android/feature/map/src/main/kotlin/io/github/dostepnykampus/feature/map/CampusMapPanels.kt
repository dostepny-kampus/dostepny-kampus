/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.area.AreaEdgeAnnouncement
import io.github.dostepnykampus.feature.map.area.MapAreas
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapLimits
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.overlay.dataDay
import io.github.dostepnykampus.feature.map.plan.FloorColumn
import io.github.dostepnykampus.feature.map.plan.hasBasicBuildingInCenter
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.scene.MapSceneState

/** Arkusz znaku z [sheet] z barierami [barriers], planem [plan] i salą [room], z katalogiem i uwagami tego stanu. */
internal fun CampusMapUiState.openSign(
    sheet: ScreenSheet,
    barriers: ShownBarriers,
    plan: ShownPlan?,
    room: OpenRoom?,
): OpenSign =
    OpenSign(sheet = sheet, barriers = barriers, catalog = catalog, plan = plan, room = room, remarks = pathSigns)

/**
 * Sterowanie, kolumna pięter i arkusze nad widokiem mapy. Mapa ukryta pod listą budynków (`plan.isHidden`) nie ma
 * ich wcale, więc fokus klawiatury nie trafia pod listę.
 *
 * Wymagania: US1.1, US2, US18.2, NFR-19
 */
@Composable
internal fun CampusMapPanels(
    state: MapSceneState,
    catalog: BuildingCatalog?,
    areas: MapAreas,
    top: Dp?,
    sheet: ScreenSheet,
    isKeyboardOpen: Boolean,
    motion: MapMotion?,
    roomCover: Dp,
    plan: PlanLink,
    panel: PanelLink,
    content: @Composable BoxScope.() -> Unit,
) {
    val moved = state.move?.camera ?: return
    val camera: () -> MapCamera = { state.focus() ?: moved }
    val topInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    val limits = state.limits ?: return
    val hasPanels = !state.isCovered && !isKeyboardOpen
    val data = state.scene?.data
    val isBasic by
        remember(moved, catalog, data) {
            derivedStateOf { hasBasicBuildingInCenter(camera = camera(), catalog = catalog, data = data) }
        }
    val hasMissingPlan = hasPanels && sheet.panel.building == null && isBasic
    val shownPlan = plan.shown.takeUnless { hasMissingPlan }
    Box(Modifier.fillMaxSize()) {
        FollowCamera(camera = camera, limits = limits, area = areas.current?.name, plan = plan) {
            if (state.isCovered) moved else camera()
        }
        val barTop = top?.takeUnless { state.isCovered }
        val underBar = barTop?.let { PaddingValues(top = it) } ?: topInset.asPaddingValues()
        if (!plan.isHidden) {
            MapOverlay(
                camera = camera,
                hasControls = state.hasControls && !isKeyboardOpen,
                dataDay = catalog?.dataDay(),
                onCameraChange = state::move,
                areas = areas,
                onAreaShow = { state.land(buildings = it, area = areas.current?.bounds) },
                modifier = Modifier.overlayArea(underBar = underBar, sheet = sheet, insets = safeOverlayInsets()),
                hasPanels = hasPanels,
                hasNotice = !isKeyboardOpen,
                hasPlan = shownPlan != null,
                hasMissingPlan = hasMissingPlan,
                motion = motion,
                controlsCover = roomCover,
                panel = panel,
                start = {
                    FloorColumn(
                        plan = shownPlan.takeUnless { plan.isWaitingForFrame },
                        onChoose = plan.onFloor,
                        onWidth = state::measureFloorColumn,
                    )
                },
                content = content,
            )
        }
    }
}

@Composable
private fun safeOverlayInsets(): WindowInsets {
    val bottom = WindowInsets.tappableElement.union(WindowInsets.ime).union(WindowInsets.displayCutout)
    return WindowInsets.safeDrawing
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
        .union(bottom.only(WindowInsetsSides.Bottom))
}

private fun Modifier.overlayArea(underBar: PaddingValues, sheet: ScreenSheet, insets: WindowInsets): Modifier {
    val area = fillMaxSize().windowInsetsPadding(insets).padding(underBar)
    val cover = sheet.cover ?: return area.padding(sheet.padding)
    return area.layout { measurable, constraints ->
        val bottom = cover().coerceIn(minimumValue = 0, maximumValue = constraints.maxHeight)
        val placeable = measurable.measure(constraints.offset(vertical = -bottom))
        layout(width = placeable.width, height = placeable.height + bottom) { placeable.place(x = 0, y = 0) }
    }
}

@Composable
private fun FollowCamera(
    camera: () -> MapCamera,
    limits: MapLimits,
    area: String?,
    plan: PlanLink,
    shownView: () -> MapCamera,
) {
    val view = camera()
    val report by rememberUpdatedState(plan.onView)
    val hide by rememberUpdatedState(plan.onHide)
    val shown by rememberUpdatedState(shownView)
    val isHidden by rememberUpdatedState(plan.isHidden)
    DisposableEffect(view) {
        if (!isHidden) report(view)
        onDispose {}
    }
    DisposableEffect(plan.isHidden) {
        if (plan.isHidden) hide() else report(shown())
        onDispose {}
    }
    DisposableEffect(Unit) { onDispose { hide() } }
    AreaEdgeAnnouncement(camera = view, limits = limits, area = area)
}
