/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.EntryPointAccessors.fromApplication
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.MapColors
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.bar.BackHeader
import io.github.dostepnykampus.core.designsystem.bar.PinnedActionBar
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton
import io.github.dostepnykampus.core.geo.allRings
import io.github.dostepnykampus.core.geo.toGeometry
import io.github.dostepnykampus.core.map.BindLifecycle
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.overlay.MapControls
import io.github.dostepnykampus.core.map.rememberNativeMap
import io.github.dostepnykampus.core.map.style.BasemapColors
import io.github.dostepnykampus.core.map.style.FRAME_BUILDINGS_SOURCE
import io.github.dostepnykampus.core.map.style.FrameColors
import io.github.dostepnykampus.core.map.style.FrameData
import io.github.dostepnykampus.core.map.style.PathColors
import io.github.dostepnykampus.core.map.style.frameMapStyle
import io.github.dostepnykampus.core.map.tiles.MapTileHttpEntryPoint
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
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Geometry
import java.io.File
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.CoroutineContext

private const val PICKER_ZOOM = 16.5
private const val RGB_MASK = 0xFFFFFF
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
    val map = Modifier.fillMaxSize().semantics { contentDescription = label }
    if (!rememberNativeMap()) {
        Box(modifier = map)
        return
    }
    val colors = DostepnyKampusTheme.mapColors
    val context = LocalContext.current
    val tiles = remember { fromApplication<MapTileHttpEntryPoint>(context.applicationContext).mapTileHttp() }
    val tileAreas = remember(tiles) { tiles.apply { install() }.newView().apply { update(listOf(TILE_AREA)) } }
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
                    .foregroundLoadColor(colors.lad.toArgb()),
            ).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
        }
    mapView.BindLifecycle(
        key = tileAreas,
        onVisible = tileAreas::setVisible,
        onHide = { tileAreas.setVisible(false) },
    )
    val empty = FrameData(EMPTY_COLLECTION, EMPTY_COLLECTION, points = emptyList())
    val styleUri by produceState<String?>(initialValue = null, colors) {
        val json: JsonElement = frameMapStyle(frameColors(colors), empty)
        val file = File(context.cacheDir, "wybor-miejsca-styl.json")
        withContext(styleIoContext()) { file.writeText(json.toString()) }
        value = Uri.fromFile(file).toString()
    }
    var loadedStyle by remember(mapView) { mutableStateOf<Style?>(null) }
    DisposableEffect(key1 = mapView, key2 = styleUri, key3 = onMapReady) {
        mapView.getMapAsync { libreMap ->
            if (loadedStyle == null) libreMap.moveCamera(start.toUpdate())
            styleUri?.let { uri -> libreMap.setStyle(Style.Builder().fromUri(uri)) { loadedStyle = it } }
            onMapReady(libreMap)
        }
        onDispose { onMapReady(null) }
    }
    DisposableEffect(key1 = loadedStyle, key2 = state.buildings) {
        loadedStyle?.getSourceAs<GeoJsonSource>(FRAME_BUILDINGS_SOURCE)?.setGeoJson(state.buildings.toString())
        onDispose {}
    }
    AndroidView(factory = { mapView }, modifier = map)
}

private fun frameColors(c: MapColors): FrameColors {
    val path = PathColors(edge = c.sciezkaBrzeg.hex(), inside = c.sciezkaWnetrze.hex(), blocked = c.tusz.hex())
    return FrameColors(
        land = c.lad.hex(),
        building = c.pwr.hex(),
        buildingOutline = c.pwrKontur.hex(),
        path = path,
        basemap =
            BasemapColors(
                green = c.zielen.hex(),
                water = c.woda.hex(),
                road = c.droga.hex(),
                roadCasing = c.drogaKontur.hex(),
                rail = c.tory.hex(),
                path = c.chodnik.hex(),
                building = c.budynek.hex(),
                buildingOutline = c.budynekKontur.hex(),
                streetName = c.napisUlica.hex(),
                waterName = c.napisWoda.hex(),
                districtName = c.napisDzielnica.hex(),
                halo = c.obwodka.hex(),
            ),
        labelSize = Typografia.napisyMapy.value.toDouble(),
    )
}

private fun styleIoContext(context: CoroutineContext = Dispatchers.IO): CoroutineContext = context

private fun MapLibreMap.toCamera(): MapCamera =
    cameraPosition.target.let {
        MapCamera(GeoPoint(longitude = it?.longitude ?: 0.0, latitude = it?.latitude ?: 0.0), cameraPosition.zoom)
    }

private fun List<GeoPoint>.midPoint(): GeoPoint {
    val lon = (minOf { it.longitude } + maxOf { it.longitude }) / 2
    val lat = (minOf { it.latitude } + maxOf { it.latitude }) / 2
    return GeoPoint(longitude = lon, latitude = lat)
}

private fun MapCamera.toUpdate() =
    CameraUpdateFactory.newLatLngZoom(LatLng(latitude = center.latitude, longitude = center.longitude), zoom)

private fun Color.hex(): String = "#%06X".format(Locale.ROOT, toArgb() and RGB_MASK)
