/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.bar.BackHeader
import io.github.dostepnykampus.core.designsystem.bar.PinnedActionBar
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton
import io.github.dostepnykampus.core.geo.allRings
import io.github.dostepnykampus.core.geo.toGeometry
import io.github.dostepnykampus.core.map.FrameMap
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.overlay.MapControls
import io.github.dostepnykampus.core.map.toCamera
import io.github.dostepnykampus.core.map.toUpdate
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.feature.capture.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Geometry
import javax.inject.Inject
import kotlin.coroutines.CoroutineContext

private const val PICKER_ZOOM = 16.5
private val MARKER_SIZE = 28.dp
private val MARKER_STROKE = 3.dp
private val MARKER_DOT = 4.dp
private val DEFAULT_START = GeoPoint(longitude = 17.0605, latitude = 51.1105)
private val TILE_AREA = CampusBounds(west = 17.00, south = 51.07, east = 17.13, north = 51.14)
private val FEATURE_CODEC = FeatureCollection.serializer(Geometry.serializer(), JsonObject.serializer())
private val EMPTY_COLLECTION: JsonElement = Json.encodeToJsonElement(FEATURE_CODEC, FeatureCollection(emptyList()))

/** Kontury budynków [buildings] jako GeoJSON i punkt początkowy [start] mapy wyboru miejsca V4. */
data class QuickMapState(val buildings: JsonElement = EMPTY_COLLECTION, val start: GeoPoint = DEFAULT_START)

/** Kontury budynków PWr i początkowy widok kamery dla mapy wyboru miejsca V4. Wymagania: NFR-23, US4.1 */
@HiltViewModel
class QuickMapViewModel
    @Inject
    constructor(catalog: BuildingCatalogRepository) : ViewModel() {
        /** Kontury budynków i punkt początkowy mapy z katalogu. */
        val state: StateFlow<QuickMapState> =
            catalog
                .catalogUpdates()
                .map { buildMapState(it.buildings) }
                .flowOn(mapComputeContext())
                .stateIn(viewModelScope, SharingStarted.Lazily, QuickMapState())
    }

internal fun mapComputeContext(context: CoroutineContext = Dispatchers.Default): CoroutineContext = context

internal fun buildMapState(buildings: List<Building>): QuickMapState {
    val features = buildings.map { Feature(it.outline.toGeometry(), JsonObject(emptyMap())) }
    val a1 = buildings.find { it.symbol == "A-1" } ?: buildings.firstOrNull()
    val pts = a1?.run { outline.allRings().flatten() }.orEmpty()
    val start = if (pts.isEmpty()) DEFAULT_START else pts.midPoint()
    return QuickMapState(Json.encodeToJsonElement(FEATURE_CODEC, FeatureCollection(features)), start)
}

/** Mapa wyboru miejsca bariery ze znacznikiem w środku. Wymagania: US4.1, NFR-23, NFR-53, NFR-18 */
@Composable
internal fun QuickPlaceMap(onConfirm: (GeoPoint) -> Unit, onBack: () -> Unit, given: QuickMapViewModel? = null) {
    val state by (given ?: hiltViewModel<QuickMapViewModel>()).state.collectAsStateWithLifecycle()
    val mapColors = DostepnyKampusTheme.mapColors
    var movedCamera by remember { mutableStateOf<MapCamera?>(null) }
    val camera = movedCamera ?: MapCamera(center = state.start, zoom = PICKER_ZOOM)
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    val currentCamera = { mapRef?.toCamera() ?: camera }
    val confirm = { onConfirm(currentCamera().center) }
    Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        BackHeader(title = stringResource(R.string.szybkie_wybierz_na_mapie), onBack = onBack)
        Box(Modifier.weight(1f).fillMaxWidth().background(mapColors.lad)) {
            MapLayer(state = state, start = camera) { mapRef = it }
            Canvas(Modifier.align(Alignment.Center).size(MARKER_SIZE)) {
                drawCircle(color = mapColors.papier)
                drawCircle(color = mapColors.tusz, style = Stroke(width = MARKER_STROKE.toPx()))
                drawCircle(color = mapColors.tusz, radius = MARKER_DOT.toPx())
            }
            MapControls(
                camera = currentCamera,
                onCameraChange = { movedCamera = it.also { moved -> mapRef?.easeCamera(moved.toUpdate()) } },
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
        PinnedActionBar { PinnedButton(stringResource(R.string.szybkie_zatwierdz_miejsce), confirm) }
    }
}

@Composable
private fun MapLayer(state: QuickMapState, start: MapCamera, onMapReady: (MapLibreMap?) -> Unit) {
    val label = stringResource(R.string.szybkie_mapa_opis)
    FrameMap(
        buildings = state.buildings,
        start = start,
        tileArea = TILE_AREA,
        styleFile = "wybor-miejsca-styl.json",
        modifier = Modifier.fillMaxSize().semantics { contentDescription = label },
        onMapReady = onMapReady,
    )
}

private fun List<GeoPoint>.midPoint(): GeoPoint {
    val lon = (minOf { it.longitude } + maxOf { it.longitude }) / 2
    val lat = (minOf { it.latitude } + maxOf { it.latitude }) / 2
    return GeoPoint(longitude = lon, latitude = lat)
}
