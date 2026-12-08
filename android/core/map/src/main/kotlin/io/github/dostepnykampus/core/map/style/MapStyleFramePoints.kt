/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.style

import androidx.compose.runtime.Immutable
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.math.cos
import kotlin.math.log2

/** Źródło punktów mapy w ramce. */
public const val FRAME_POINTS_SOURCE: String = "punkty_ramki"

/** Warstwa znaków punktów mapy w ramce. */
public const val FRAME_POINTS_LAYER: String = "punkty_ramki_znaki"

/** Pole identyfikatora punktu w obiekcie źródła. */
public const val FRAME_POINT_ID: String = "id"

private const val IMAGE = "obraz"
private const val SELECTED = "wybrany"
private const val SELECTED_SIZE = 1.25
private const val FRAME_WIDTH_DP = 320.0
private const val FRAME_HEIGHT_DP = 340.0
private const val TILE_DP = 512.0
private const val DEGREES = 360.0
private const val MARGIN = 1.6
private const val MIN_ZOOM = 12.0
private const val SINGLE_ZOOM = 17.0

/**
 * Punkt mapy w ramce podany przez ekran, np. zgłoszenie do sprawdzenia na R1.
 *
 * @property id identyfikator punktu, który wraca przy dotknięciu znaku
 * @property location położenie znaku
 * @property image nazwa obrazu znaku w stylu mapy
 * @property name nazwa znaku dla TalkBack
 */
@Immutable
public data class FramePoint(val id: String, val location: GeoPoint, val image: String, val name: String)

/**
 * Źródło GeoJSON z punktami [points]: każdy punkt ma identyfikator, obraz znaku i stan wybrany, gdy jego
 * identyfikator to [selected].
 *
 * Wymagania: NFR-18
 */
public fun framePointsSource(points: List<FramePoint>, selected: String?): JsonObject =
    geoJsonSource(
        buildJsonObject {
            put(key = "type", value = "FeatureCollection")
            put(key = "features", element = buildJsonArray { points.forEach { add(it.feature(it.id == selected)) } })
        },
    )

/**
 * Warstwa znaków punktów: obraz z pola punktu zakotwiczony dolną krawędzią w punkcie, znak wybrany większy i nad
 * pozostałymi, znaki rysują się także wtedy, gdy na siebie nachodzą, żeby żaden punkt nie znikał z mapy.
 *
 * Wymagania: NFR-17
 */
public fun framePointsLayer(): JsonObject =
    symbolLayer(
        id = FRAME_POINTS_LAYER,
        source = FRAME_POINTS_SOURCE,
        image = property(IMAGE),
        OVERLAP,
        "icon-anchor" to JsonPrimitive("bottom"),
        "icon-size" to expression("case", property(SELECTED), JsonPrimitive(SELECTED_SIZE), JsonPrimitive(1.0)),
        "symbol-sort-key" to expression("case", property(SELECTED), JsonPrimitive(1), JsonPrimitive(0)),
    )

/** Prostokąt obejmujący punkty [points], do którego kamera ustawia mapę; `null` bez punktów. */
public fun framePointsBounds(points: List<FramePoint>): CampusBounds? =
    points.map { it.location }.takeIf { it.isNotEmpty() }?.let { all ->
        CampusBounds(
            west = all.minOf { it.longitude },
            south = all.minOf { it.latitude },
            east = all.maxOf { it.longitude },
            north = all.maxOf { it.latitude },
        )
    }

/**
 * Kamera, która obejmuje wszystkie punkty [points] w ramce 320 × 340 dp z zapasem na znak;
 * jeden punkt leży pośrodku w powiększeniu 17. `null` bez punktów.
 *
 * Wymagania: US10.4
 */
public fun framePointsCamera(points: List<FramePoint>): MapCamera? =
    framePointsBounds(points)?.let { box ->
        val center =
            GeoPoint(longitude = (box.west + box.east) / 2, latitude = (box.south + box.north) / 2)
        val lonSpan = (box.east - box.west) * MARGIN
        val latSpan = (box.north - box.south) * MARGIN
        val fitLon = log2(FRAME_WIDTH_DP * DEGREES / (TILE_DP * lonSpan))
        val fitLat = log2(FRAME_HEIGHT_DP * DEGREES * cos(Math.toRadians(center.latitude)) / (TILE_DP * latSpan))
        val zoom = listOf(fitLon, fitLat).min().coerceIn(minimumValue = MIN_ZOOM, maximumValue = SINGLE_ZOOM)
        MapCamera(center = center, zoom = zoom)
    }

private fun FramePoint.feature(isSelected: Boolean): JsonObject =
    buildJsonObject {
        put(key = "type", value = "Feature")
        put(
            key = "geometry",
            element =
                buildJsonObject {
                    put(key = "type", value = "Point")
                    put(key = "coordinates", element = numbers(location.longitude, location.latitude))
                },
        )
        put(
            key = "properties",
            element =
                buildJsonObject {
                    put(key = FRAME_POINT_ID, value = id)
                    put(key = IMAGE, value = image)
                    put(key = SELECTED, value = isSelected)
                },
        )
    }
