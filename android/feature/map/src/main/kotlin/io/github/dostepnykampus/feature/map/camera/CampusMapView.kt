/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.github.dostepnykampus.core.designsystem.MapColors
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.map.style.BasemapColors
import io.github.dostepnykampus.core.map.style.PathColors
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.MapSelection
import io.github.dostepnykampus.feature.map.campus.PlanRenderState
import io.github.dostepnykampus.feature.map.style.Basemap
import io.github.dostepnykampus.feature.map.style.MapStyleColors
import io.github.dostepnykampus.feature.map.style.PlanColors
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import java.util.Locale

private const val RGB_MASK = 0xFFFFFF
private const val MAPLIBRE_PADDING_SIDES = 4

/** Widok mapy za interfejsem: ekran i jego testy nie zależą od natywnej biblioteki mapy. */
fun interface CampusMapView {
    /** Czy widok potwierdza wyrenderowanie planu po przekazaniu mu danych. */
    val hasPlanFrameObserver: Boolean
        get() = false

    /**
     * Mapa [data] z zaznaczeniem [selection] po ruchu [move] (raz na ruch) do punktu na środku części odkrytej
     * spod krawędzi [inset], których zmiana nie rusza obrazu; granice w spoczynku i podkład z [frame]. Start
     * i koniec ruchu zgłasza do [motion], punkt po geście przez [onCameraIdle]. Przez [onBuildingsTouch] zgłasza
     * symbole dotkniętego konturu, przy dotknięciu obok konturów symbole w zasięgu, a przy pustej mapie pustą
     * listę. Przez [onSignTouch] zgłasza rodzaj i identyfikator obiektu dotkniętego znaku, bez konturu pod nim.
     *
     * Wymagania: US1.5, US2.1, NFR-56
     */
    @Composable
    fun Show(
        data: CampusMapData,
        selection: MapSelection,
        move: CameraTransition,
        inset: MapInset,
        frame: MapFrame,
        motion: MapMotion?,
        onCameraIdle: (MapCamera) -> Unit,
        onBuildingsTouch: (List<String>) -> Unit,
        onSignTouch: (TouchSign, String) -> Unit,
        modifier: Modifier,
    )
}

/**
 * Geometria mapy z jednego pomiaru: granice kamery [limits] (`null` bez terenu) i obszar podkładu [basemap]
 * (`null` bez terenu albo przed pomiarem mapy, [isMeasured]) oraz opcjonalne potwierdzenie planu [planRender].
 *
 * Wymagania: NFR-39, BR-G5
 */
class MapFrame internal constructor(
    internal val limits: MapLimits?,
    internal val basemap: Basemap?,
    private val isMeasured: Boolean,
    internal val planRender: PlanRenderState? = null,
) {
    /** Granice kamery w spoczynku: [limits] po pomiarze mapy, przed pomiarem `null`. */
    internal fun restLimits(): MapLimits? = limits.takeIf { isMeasured }

    /** Udostępnia widokowi stan potwierdzenia planu [state] przy tej samej geometrii mapy. */
    internal fun withPlanRender(state: PlanRenderState?): MapFrame = MapFrame(limits, basemap, isMeasured, state)
}

/**
 * Geometria mapy o rozmiarze [size] w pikselach dla terenu [bounds]: granice kamery pod zasłoniętą górą [top]
 * w pikselach i obszar podkładu na całej mapie.
 *
 * Wymagania: NFR-39, BR-G5
 */
internal fun Density.frameOf(bounds: CampusBounds?, size: IntSize, top: Double): MapFrame {
    val isMeasured = size != IntSize.Zero
    return MapFrame(
        limits = mapLimits(bounds, size.belowTop(top)),
        basemap = mapLimits(bounds, size).takeIf { isMeasured }?.basemap,
        isMeasured = isMeasured,
    )
}

/**
 * Granice widoku mapy o rozmiarze [size] w pikselach w obszarze [bounds]; `null` bez obszaru.
 *
 * Wymagania: NFR-39, NFR-53
 */
internal fun Density.mapLimits(bounds: CampusBounds?, size: IntSize): MapLimits? =
    bounds?.let { area ->
        val width = size.width.toDp().value
        val height = size.height.toDp().value
        MapLimits(area, widthDp = width.toDouble(), heightDp = height.toDouble())
    }

/**
 * Wygląd stylu mapy z palety mapy motywu, z napisami podkładu powiększonymi o [fontScale]. Wymagania: NFR-16, US1.4
 */
@Composable
@ReadOnlyComposable
internal fun MapColors.styleColors(fontScale: Float = 1f): MapStyleColors =
    MapStyleColors(
        land = lad.hex(),
        building = pwr.hex(),
        buildingOutline = pwrKontur.hex(),
        selectedOutline = pwrWybrany.hex(),
        plan =
            PlanColors(
                classroom = pSala.hex(),
                corridor = pKorytarz.hex(),
                other = pInne.hex(),
                elevator = pWinda.hex(),
                toilet = pWc.hex(),
                wall = pKontur.hex(),
                floorWall = pwrKontur.hex(),
                chosen = pWybrana.hex(),
                chosenOutline = pWybranaKontur.hex(),
            ),
        basicBuilding = pwrPodstawowy.hex(),
        basemap =
            BasemapColors(
                green = zielen.hex(),
                water = woda.hex(),
                road = droga.hex(),
                roadCasing = drogaKontur.hex(),
                rail = tory.hex(),
                path = chodnik.hex(),
                building = budynek.hex(),
                buildingOutline = budynekKontur.hex(),
                streetName = napisUlica.hex(),
                waterName = napisWoda.hex(),
                districtName = napisDzielnica.hex(),
                halo = obwodka.hex(),
            ),
        labelSize = (Typografia.napisyMapy.value * fontScale).toDouble(),
        path = PathColors(edge = sciezkaBrzeg.hex(), inside = sciezkaWnetrze.hex(), blocked = tusz.hex()),
    )

internal fun Color.hex(): String = "#%06X".format(Locale.ROOT, toArgb() and RGB_MASK)

/**
 * Krawędzie mapy zasłonięte w pikselach: [top] przez górny pasek, [bottom] przez arkusz V2, [end] przez arkusz
 * z boku przy prawej krawędzi. Ruch kamery stawia swój punkt w środku części odkrytej
 * ([CoveredEdges]), a kamera MapLibre nie ma dopełnienia.
 *
 * Wymagania: US2.8, NFR-51, NFR-56
 */
data class MapInset(val top: Double = 0.0, val bottom: Double = 0.0, val end: Double = 0.0)

/** Rozmiar części mapy pod zasłoniętą górą [top] w pikselach. */
internal fun IntSize.belowTop(top: Double): IntSize = IntSize(width, (height - top).toInt().coerceAtLeast(0))

internal fun MapCamera.toPosition(): CameraPosition =
    CameraPosition
        .Builder()
        .target(LatLng(latitude = center.latitude, longitude = center.longitude))
        .zoom(zoom)
        .padding(DoubleArray(size = MAPLIBRE_PADDING_SIDES))
        .build()

internal fun CameraPosition.toCamera(): MapCamera =
    MapCamera(
        center = GeoPoint(longitude = target?.longitude ?: 0.0, latitude = target?.latitude ?: 0.0),
        zoom = zoom,
    )
