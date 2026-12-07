/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

package io.github.dostepnykampus.feature.capture.measure

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.map.CAMPUS_TILE_AREA
import io.github.dostepnykampus.core.map.FrameMap
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.overlay.MapControls
import io.github.dostepnykampus.core.map.toCamera
import io.github.dostepnykampus.core.map.toUpdate
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.capture.R
import kotlinx.serialization.json.JsonElement
import org.maplibre.android.maps.MapLibreMap

private const val MAP_ZOOM = 18.0
private val MAP_HEIGHT = 240.dp
private val MARKER_RADIUS = 9.dp
private val MARKER_STROKE = 2.dp
private val MARKER_DOT = 3.dp

/**
 * Mapa korekty punktu bariery w C1 poza planem piętra: punkt stoi na środku, a przesunięcie mapy gestem albo
 * przyciskami zgłasza przez [onMove] nowe położenie środka. Pokazuje się po wyborze budynku albo „Poza budynkiem”,
 * gdy nie wybrano piętra.
 *
 * @param state zakończony pomiar z punktem bariery
 * @param buildings kontury budynków jako GeoJSON
 * @param paths odcinki ścieżek dostosowanych jako GeoJSON
 * @param onMove nowe położenie punktu bariery
 *
 * Wymagania: US6.4, BR-G1, NFR-3, NFR-53, US1.4
 */
@Composable
internal fun MeasureMapCorrection(
    state: MeasureUiState.Finished,
    buildings: JsonElement,
    paths: JsonElement,
    onMove: (GeoPoint) -> Unit,
) {
    val isDecided = state.place is PlaceChoice.Chosen || state.place == PlaceChoice.Outside
    if (!isDecided || state.floorId != null) return
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        if (state.corrected != null) Text(stringResource(R.string.pomiar_plan_korekta))
        Text(stringResource(R.string.pomiar_plan_przesun))
        key(state.average) {
            CorrectionMap(point = state.point, buildings = buildings, paths = paths, onMove = onMove)
        }
    }
}

@Composable
private fun CorrectionMap(point: GeoPoint, buildings: JsonElement, paths: JsonElement, onMove: (GeoPoint) -> Unit) {
    val colors = DostepnyKampusTheme.mapColors
    val label = stringResource(R.string.pomiar_mapa_opis)
    val start = remember { MapCamera(center = point, zoom = MAP_ZOOM) }
    var zoom by remember { mutableDoubleStateOf(MAP_ZOOM) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    val camera = { mapRef?.toCamera() ?: MapCamera(center = point, zoom = zoom) }
    val move by rememberUpdatedState(onMove)
    DisposableEffect(mapRef) {
        val stop = mapRef?.reportGestures { move(it) }
        onDispose { stop?.invoke() }
    }
    val frame =
        Modifier
            .fillMaxWidth()
            .height(MAP_HEIGHT)
            .clipToBounds()
            .background(colors.lad)
    Box(frame) {
        FrameMap(
            buildings = buildings,
            paths = paths,
            start = start,
            tileArea = CAMPUS_TILE_AREA,
            styleFile = "korekta-punktu-styl.json",
            modifier = Modifier.fillMaxSize().semantics { contentDescription = label },
            onMapReady = { mapRef = it },
        )
        Canvas(Modifier.align(Alignment.Center).size(MARKER_RADIUS * 2)) {
            drawCircle(color = colors.papier)
            drawCircle(color = colors.tusz, style = Stroke(width = MARKER_STROKE.toPx()))
            drawCircle(color = colors.tusz, radius = MARKER_DOT.toPx())
        }
        MapControls(
            camera = camera,
            onCameraChange = { moved ->
                zoom = moved.zoom
                mapRef?.easeCamera(moved.toUpdate())
                move(moved.center)
            },
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

private fun MapLibreMap.reportGestures(onMove: (GeoPoint) -> Unit): () -> Unit {
    var isByUser = false
    val started =
        MapLibreMap.OnCameraMoveStartedListener { reason ->
            isByUser = reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE
        }
    val idle =
        MapLibreMap.OnCameraIdleListener {
            if (isByUser) onMove(toCamera().center)
            isByUser = false
        }
    addOnCameraMoveStartedListener(started)
    addOnCameraIdleListener(idle)
    return {
        removeOnCameraMoveStartedListener(started)
        removeOnCameraIdleListener(idle)
    }
}
