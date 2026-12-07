/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map

import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import dagger.hilt.android.EntryPointAccessors.fromApplication
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.MapColors
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.style.BasemapColors
import io.github.dostepnykampus.core.map.style.FRAME_BUILDINGS_SOURCE
import io.github.dostepnykampus.core.map.style.FrameColors
import io.github.dostepnykampus.core.map.style.FrameData
import io.github.dostepnykampus.core.map.style.FramePoint
import io.github.dostepnykampus.core.map.style.PATHS_SOURCE
import io.github.dostepnykampus.core.map.style.PathColors
import io.github.dostepnykampus.core.map.style.frameMapStyle
import io.github.dostepnykampus.core.map.tiles.MapTileHttpEntryPoint
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.PathNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdate
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import java.io.File
import java.util.Locale
import kotlin.coroutines.CoroutineContext

private const val RGB_MASK = 0xFFFFFF

private val NO_PATHS: JsonElement = framePaths(PathNetwork.EMPTY)

/**
 * Znaki punktów dla [FrameMap].
 *
 * @property points punkty ze znakami
 * @property images obrazy znaków według nazwy z punktu
 */
@Immutable
public data class FrameSigns(val points: List<FramePoint> = emptyList(), val images: Map<String, Bitmap> = emptyMap())

/**
 * Mapa kampusu w ramce ekranu: podkład, budynki PWr i ścieżki ze stylu [frameMapStyle], bez własnych gestów ekranu.
 * Bez biblioteki natywnej zajmuje miejsce bez rysowania. Styl powstaje raz w pliku [styleFile] pamięci podręcznej,
 * a kontury [buildings] i odcinki [paths] trafiają do źródeł po wczytaniu stylu. Kafelki podkładu tylko z obszaru
 * [tileArea]. Znaki [signs] stoją na swoich położeniach, a ich obrazy wchodzą do stylu pod nazwami z punktów.
 *
 * @param buildings kontury budynków jako GeoJSON
 * @param start początkowy widok kamery
 * @param tileArea obszar, z którego pobierane są kafelki
 * @param styleFile nazwa pliku stylu w pamięci podręcznej aplikacji
 * @param modifier rozmiar i położenie mapy
 * @param signs punkty ze znakami
 * @param paths odcinki ścieżek dostosowanych jako GeoJSON z [framePaths]; bez ścieżek, gdy pominięte
 * @param onMapReady mapa po utworzeniu albo `null` po zwolnieniu
 *
 * Wymagania: NFR-39, NFR-53
 */
@Composable
public fun FrameMap(
    buildings: JsonElement,
    start: MapCamera,
    tileArea: CampusBounds,
    styleFile: String,
    modifier: Modifier = Modifier,
    signs: FrameSigns = FrameSigns(),
    paths: JsonElement = NO_PATHS,
    onMapReady: (MapLibreMap?) -> Unit = {},
) {
    if (!rememberNativeMap()) {
        Box(modifier = modifier)
        return
    }
    val colors = DostepnyKampusTheme.mapColors
    val context = LocalContext.current
    val tiles = remember { fromApplication<MapTileHttpEntryPoint>(context.applicationContext).mapTileHttp() }
    val tileAreas = remember(tiles) { tiles.apply { install() }.newView().apply { update(listOf(tileArea)) } }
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
    val styleUri by produceState<String?>(initialValue = null, key1 = colors, key2 = styleFile, key3 = signs) {
        val empty = FrameData(buildings = buildings, paths = NO_PATHS, points = signs.points)
        val json: JsonElement = frameMapStyle(colors.frameColors(), empty)
        val file = File(context.cacheDir, styleFile)
        withContext(styleIoContext()) { file.writeText(json.toString()) }
        value = Uri.fromFile(file).toString()
    }
    var loadedStyle by remember(mapView) { mutableStateOf<Style?>(null) }
    DisposableEffect(key1 = mapView, key2 = styleUri, key3 = onMapReady) {
        mapView.getMapAsync { libreMap ->
            if (loadedStyle == null) libreMap.moveCamera(start.toUpdate())
            styleUri?.let { uri ->
                libreMap.setStyle(Style.Builder().fromUri(uri)) { style ->
                    signs.images.forEach { (name, image) -> style.addImage(name, image) }
                    loadedStyle = style
                }
            }
            onMapReady(libreMap)
        }
        onDispose { onMapReady(null) }
    }
    DisposableEffect(key1 = loadedStyle, key2 = buildings) {
        loadedStyle?.getSourceAs<GeoJsonSource>(FRAME_BUILDINGS_SOURCE)?.setGeoJson(buildings.toString())
        onDispose {}
    }
    DisposableEffect(key1 = loadedStyle, key2 = paths) {
        loadedStyle?.getSourceAs<GeoJsonSource>(PATHS_SOURCE)?.setGeoJson(paths.toString())
        onDispose {}
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

/** Kamera mapy jako [MapCamera]: środek i powiększenie. */
public fun MapLibreMap.toCamera(): MapCamera =
    cameraPosition.target.let {
        MapCamera(GeoPoint(longitude = it?.longitude ?: 0.0, latitude = it?.latitude ?: 0.0), cameraPosition.zoom)
    }

/** Ruch kamery mapy do widoku [MapCamera]. */
public fun MapCamera.toUpdate(): CameraUpdate =
    CameraUpdateFactory.newLatLngZoom(LatLng(latitude = center.latitude, longitude = center.longitude), zoom)

/** Barwy mapy w ramce z tokenów `mapa.kolory` motywu. */
public fun MapColors.frameColors(): FrameColors {
    val c = this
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

private fun Color.hex(): String = "#%06X".format(Locale.ROOT, toArgb() and RGB_MASK)
