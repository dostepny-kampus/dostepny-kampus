/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.MapColors
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import io.github.dostepnykampus.core.designsystem.map.FloorOption
import io.github.dostepnykampus.core.designsystem.map.FloorOptions
import io.github.dostepnykampus.core.designsystem.map.FloorPicker
import io.github.dostepnykampus.core.designsystem.map.FloorPickerLayout
import io.github.dostepnykampus.core.geo.allRings
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.mercatorY
import io.github.dostepnykampus.core.map.camera.shiftedEast
import io.github.dostepnykampus.core.map.camera.shiftedNorth
import io.github.dostepnykampus.core.map.overlay.MapControls
import io.github.dostepnykampus.core.model.GeoArea
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.capture.R

private const val START_ZOOM = 19.0
private const val MIN_ZOOM = 16.0

private data class LoadedPlan(val rooms: RoomList?)

/** Pobiera piętra potwierdzonego budynku i przekazuje zmianę piętra albo położenia. Wymagania: US6.3 */
@Composable
internal fun MeasureFloorCorrection(
    state: MeasureUiState.Finished,
    plans: FloorPlans,
    onCorrection: (String, String, GeoPoint?) -> Unit,
) {
    val symbol = (state.place as? PlaceChoice.Chosen)?.run { building.symbol } ?: return
    key(symbol) {
        val floors by produceState(emptyList<Floor>(), plans) {
            val stored = plans.floors(symbol)
            if (stored == null) plans.download(symbol)
            val available = stored ?: plans.floors(symbol)
            value = available?.run { floors }.orEmpty()
        }
        if (floors.isNotEmpty()) {
            val floor = floors.firstOrNull { it.id == state.floorId }
            Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
                Text(stringResource(R.string.pomiar_plan_pietra), style = MaterialTheme.typography.titleMedium)
                FloorPicker(
                    options = FloorOptions(floors.map { FloorOption(key = it.id, label = it.label) }),
                    selectedKey = floor?.id,
                    onSelect = { onCorrection(symbol, it.key, null) },
                    layout = FloorPickerLayout.CHIPS,
                )
                if (floor != null) {
                    key(floor.id) {
                        SelectedFloorPlan(symbol = symbol, floorId = floor.id, plans = plans, state = state) {
                            onCorrection(symbol, floor.id, it)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedFloorPlan(
    symbol: String,
    floorId: String,
    plans: FloorPlans,
    state: MeasureUiState.Finished,
    onMove: (GeoPoint) -> Unit,
) {
    val loaded by produceState<LoadedPlan?>(null, plans) {
        value = LoadedPlan(plans.rooms(symbol, floorId))
    }
    val result = loaded ?: return
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        val plan = result.rooms
        if (plan == null) {
            Text(stringResource(R.string.pomiar_plan_niedostepny))
        } else {
            if (state.corrected != null) Text(stringResource(R.string.pomiar_plan_korekta))
            Text(stringResource(R.string.pomiar_plan_przesun))
            CorrectionPlan(rooms = plan, point = state.point, onMove = onMove)
            Text(stringResource(R.string.formularz_zrodlo_pieter, plan.source))
        }
    }
}

/** Koryguje punkt [point] na planie [rooms] i zgłasza jego nową pozycję przez [onMove]. Wymagania: US6.3, NFR-53 */
@Composable
internal fun CorrectionPlan(rooms: RoomList, point: GeoPoint, onMove: (GeoPoint) -> Unit) {
    val colors = DostepnyKampusTheme.mapColors
    var zoom by rememberSaveable { mutableDoubleStateOf(START_ZOOM) }
    val camera = MapCamera(center = point, zoom = zoom)
    val current by rememberUpdatedState(camera)
    val move by rememberUpdatedState(onMove)
    val instruction = stringResource(R.string.pomiar_plan_przesun)
    val height = if (currentLayoutFit().isShortWindow) 160.dp else 240.dp
    val planBox =
        Modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .background(colors.lad)
    val taps =
        Modifier.pointerInput(rooms) {
            detectTapGestures { tap ->
                val east = (tap.x - size.width / 2f).toDp().value.toDouble()
                val north = (size.height / 2f - tap.y).toDp().value.toDouble()
                val shifted = current.shiftedEast(east).shiftedNorth(north)
                move(shifted.center)
            }
        }
    val drags =
        Modifier.pointerInput(rooms) {
            var dragged = current
            detectDragGestures(onDragStart = { dragged = current }) { change, delta ->
                change.consume()
                val east = -delta.x.toDouble() / density
                val north = delta.y.toDouble() / density
                dragged = dragged.shiftedEast(east).shiftedNorth(north)
                move(dragged.center)
            }
        }
    Box(planBox) {
        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = instruction }
                .then(taps)
                .then(drags),
        ) {
            drawPlan(rooms, camera, colors)
        }
        MapControls(
            camera = { camera },
            onCameraChange = { changed ->
                zoom = changed.zoom.coerceAtLeast(MIN_ZOOM)
                if (changed.center != camera.center) onMove(changed.center)
            },
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

private fun DrawScope.drawPlan(rooms: RoomList, camera: MapCamera, colors: MapColors) {
    drawPath(planPath(rooms.floorOutline, camera), colors.papier)
    rooms.rooms.forEach { room ->
        val path = planPath(room.geometry, camera)
        drawPath(path, colors.pwr)
        drawPath(path, colors.pwrKontur, style = Stroke(width = 1.dp.toPx()))
    }
    drawCircle(color = colors.papier, radius = 9.dp.toPx())
    drawCircle(color = colors.tusz, radius = 9.dp.toPx(), style = Stroke(width = 2.dp.toPx()))
    drawCircle(color = colors.tusz, radius = 3.dp.toPx())
}

private fun DrawScope.planPath(area: GeoArea, camera: MapCamera): Path {
    val longitude = camera.center.longitude
    val north = mercatorY(camera.center.latitude)
    val eastStep = camera.shiftedEast(1.0).center.longitude - longitude
    val northStep = mercatorY(camera.shiftedNorth(1.0).center.latitude) - north
    return Path().apply {
        fillType = PathFillType.EvenOdd
        area.allRings().forEach { ring ->
            ring.forEachIndexed { index, point ->
                val x = center.x + ((point.longitude - longitude) / eastStep).toFloat().dp.toPx()
                val y = center.y - ((mercatorY(point.latitude) - north) / northStep).toFloat().dp.toPx()
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
            if (ring.isNotEmpty()) close()
        }
    }
}
