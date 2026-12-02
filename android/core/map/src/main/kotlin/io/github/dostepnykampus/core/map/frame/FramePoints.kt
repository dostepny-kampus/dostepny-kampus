/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.frame

import androidx.compose.runtime.Immutable
import io.github.dostepnykampus.core.map.style.OVERLAP
import io.github.dostepnykampus.core.map.style.expression
import io.github.dostepnykampus.core.map.style.geoJsonSource
import io.github.dostepnykampus.core.map.style.numbers
import io.github.dostepnykampus.core.map.style.property
import io.github.dostepnykampus.core.map.style.symbolLayer
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Źródło punktów mapy w ramce. */
public const val FRAME_POINTS_SOURCE: String = "punkty_ramki"

/** Warstwa znaków punktów mapy w ramce. */
public const val FRAME_POINTS_LAYER: String = "punkty_ramki_znaki"

/** Pole identyfikatora punktu w obiekcie źródła. */
public const val FRAME_POINT_ID: String = "id"

private const val IMAGE = "obraz"
private const val SELECTED = "wybrany"
private const val SELECTED_SIZE = 1.25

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
 * Warstwa znaków punktów: obraz z pola punktu, znak wybrany większy i nad pozostałymi, znaki rysują się także
 * wtedy, gdy na siebie nachodzą, żeby żaden punkt nie znikał z mapy.
 *
 * Wymagania: NFR-17
 */
public fun framePointsLayer(): JsonObject =
    symbolLayer(
        id = FRAME_POINTS_LAYER,
        source = FRAME_POINTS_SOURCE,
        image = property(IMAGE),
        OVERLAP,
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
