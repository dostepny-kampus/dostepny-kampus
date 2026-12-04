/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import android.content.Context
import android.net.Uri
import android.view.View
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.bar.BackHeader
import io.github.dostepnykampus.core.designsystem.bar.PinnedActionBar
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton
import io.github.dostepnykampus.core.geo.allRings
import io.github.dostepnykampus.core.geo.toGeometry
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.START_ZOOM
import io.github.dostepnykampus.core.map.overlay.MapControls
import io.github.dostepnykampus.core.map.rememberNativeMap
import io.github.dostepnykampus.core.map.style.FrameColors
import io.github.dostepnykampus.core.map.style.FrameData
import io.github.dostepnykampus.core.map.style.PathColors
import io.github.dostepnykampus.core.map.style.frameMapStyle
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.feature.capture.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Geometry
import java.io.File
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.CoroutineContext

private const val STOP_TIMEOUT_MS = 5_000L
private const val START_BUILDING = "A-1"
private const val RGB_MASK = 0xFFFFFF
private const val STYLE_FILE = "wybor-miejsca-styl.json"
private val MARKER_SIZE = 28.dp
private val MARKER_STROKE = 3.dp
private val MARKER_DOT = 4.dp
private val DEFAULT_START = GeoPoint(longitude = 17.0605, latitude = 51.1105)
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
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), QuickMapState())
    }

internal fun mapComputeContext(context: CoroutineContext = Dispatchers.Default): CoroutineContext = context

internal fun buildMapState(buildings: List<Building>): QuickMapState {
    val features = buildings.map { Feature(it.outline.toGeometry(), JsonObject(emptyMap())) }
    val rings =
        (buildings.firstOrNull { it.symbol == START_BUILDING } ?: buildings.firstOrNull())
            ?.run { outline.allRings().flatten() }
            .orEmpty()
    val start =
        rings.takeIf { it.isNotEmpty() }?.let { pts ->
            GeoPoint(longitude = pts.mid(GeoPoint::longitude), latitude = pts.mid(GeoPoint::latitude))
        } ?: DEFAULT_START
    return QuickMapState(Json.encodeToJsonElement(FEATURE_CODEC, FeatureCollection(features)), start)
}

/** Mapa wyboru miejsca bariery ze znacznikiem w środku. Wymagania: US4.1, NFR-23, NFR-53, NFR-18 */
@Composable
internal fun QuickPlaceMap(
    onConfirm: (GeoPoint) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    given: QuickMapViewModel? = null,
) {
    val state by (given ?: hiltViewModel<QuickMapViewModel>()).state.collectAsStateWithLifecycle()
    val mapColors = DostepnyKampusTheme.mapColors
    var movedCamera by remember { mutableStateOf<MapCamera?>(null) }
    val camera = movedCamera ?: MapCamera(center = state.start, zoom = START_ZOOM)
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    val currentCamera = { mapRef?.toCamera() ?: camera }
    val confirm = { onConfirm(currentCamera().center) }
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            BackHeader(title = stringResource(R.string.szybkie_wybierz_na_mapie), onBack = onBack)
            Box(Modifier.weight(1f).fillMaxWidth().background(mapColors.lad)) {
                MapLayer(buildings = state.buildings, start = camera) { mapRef = it }
                Canvas(Modifier.align(Alignment.Center).size(MARKER_SIZE)) {
                    drawCircle(color = mapColors.papier)
                    drawCircle(color = mapColors.tusz, style = Stroke(width = MARKER_STROKE.toPx()))
                    drawCircle(color = mapColors.tusz, radius = MARKER_DOT.toPx())
                }
                MapControls(
                    camera = currentCamera,
                    onCameraChange = { moved ->
                        movedCamera = moved
                        mapRef?.easeCamera(moved.toUpdate())
                    },
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
            PinnedActionBar { PinnedButton(stringResource(R.string.szybkie_zatwierdz_miejsce), confirm) }
        }
    }
}

@Composable
private fun MapLayer(buildings: JsonElement, start: MapCamera, onMapReady: (MapLibreMap?) -> Unit) {
    val label = stringResource(R.string.szybkie_mapa_opis)
    val map = Modifier.fillMaxSize().semantics { contentDescription = label }
    if (!rememberNativeMap()) {
        Box(modifier = map)
        return
    }
    val colors = DostepnyKampusTheme.mapColors
    val context = LocalContext.current
    val mapView = rememberLifecycleMapView(context, colors.lad.toArgb())
    val styleJson: JsonElement =
        remember(colors, buildings) {
            val frame =
                FrameColors(
                    land = colors.lad.hex(),
                    building = colors.pwr.hex(),
                    buildingOutline = colors.pwrKontur.hex(),
                    path =
                        PathColors(
                            edge = colors.sciezkaBrzeg.hex(),
                            inside = colors.sciezkaWnetrze.hex(),
                            blocked = colors.tusz.hex(),
                        ),
                    basemap = null,
                    labelSize = Typografia.napisyMapy.value.toDouble(),
                )
            frameMapStyle(frame, FrameData(buildings, EMPTY_COLLECTION, points = emptyList()))
        }
    val styleUri by produceState<String?>(initialValue = null, styleJson) {
        val file = File(context.cacheDir, STYLE_FILE)
        withContext(styleIoContext()) { file.writeText(styleJson.toString()) }
        value = Uri.fromFile(file).toString()
    }
    var isCentered by remember(mapView) { mutableStateOf(false) }
    val mapReady by rememberUpdatedState(onMapReady)
    DisposableEffect(mapView, styleUri) {
        mapView.getMapAsync { libreMap ->
            if (!isCentered) {
                libreMap.moveCamera(start.toUpdate())
                isCentered = true
            }
            styleUri?.let { libreMap.setStyle(Style.Builder().fromUri(it)) }
            mapReady(libreMap)
        }
        onDispose { mapReady(null) }
    }
    AndroidView(factory = { mapView }, modifier = map)
}

@Composable
private fun rememberLifecycleMapView(context: Context, background: Int): MapView {
    val mapView =
        remember {
            MapLibre.getInstance(context)
            MapView(
                context,
                MapLibreMapOptions
                    .createFromAttributes(context)
                    .textureMode(true)
                    .logoEnabled(false)
                    .attributionEnabled(false)
                    .rotateGesturesEnabled(false)
                    .tiltGesturesEnabled(false)
                    .foregroundLoadColor(background),
            ).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
        }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        mapView.onCreate(null)
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    Lifecycle.Event.ON_CREATE, Lifecycle.Event.ON_DESTROY, Lifecycle.Event.ON_ANY -> Unit
                }
            }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }
    return mapView
}

private fun styleIoContext(context: CoroutineContext = Dispatchers.IO): CoroutineContext = context

private fun MapLibreMap.toCamera(): MapCamera =
    cameraPosition.target.let {
        MapCamera(GeoPoint(longitude = it?.longitude ?: 0.0, latitude = it?.latitude ?: 0.0), cameraPosition.zoom)
    }

private fun List<GeoPoint>.mid(axis: (GeoPoint) -> Double): Double = (minOf(axis) + maxOf(axis)) / 2

private fun MapCamera.toUpdate() =
    CameraUpdateFactory.newCameraPosition(
        CameraPosition
            .Builder()
            .target(LatLng(latitude = center.latitude, longitude = center.longitude))
            .zoom(zoom)
            .build(),
    )

private fun Color.hex(): String = "#%06X".format(Locale.ROOT, toArgb() and RGB_MASK)
