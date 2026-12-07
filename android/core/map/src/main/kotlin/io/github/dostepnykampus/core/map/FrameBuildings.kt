/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map

import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoArea
import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Obszar kampusu, z którego mapa w ramce pobiera kafelki podkładu. */
public val CAMPUS_TILE_AREA: CampusBounds = CampusBounds(west = 17.00, south = 51.07, east = 17.13, north = 51.14)

/**
 * Kontury [outlines] jako zbiór obiektów GeoJSON dla parametru `buildings` mapy [FrameMap].
 *
 * Wymagania: NFR-53
 */
public fun frameBuildings(outlines: List<GeoArea>): JsonElement =
    buildJsonObject {
        put(key = "type", value = "FeatureCollection")
        put(key = "features", element = JsonArray(outlines.map { it.feature() }))
    }

private fun GeoArea.feature(): JsonObject =
    buildJsonObject {
        put(key = "type", value = "Feature")
        put(key = "geometry", element = geometry())
        put(key = "properties", element = JsonObject(emptyMap()))
    }

private fun GeoArea.geometry(): JsonObject =
    when (this) {
        is GeoPolygon -> geometry(type = "Polygon", coordinates = coordinates())
        is GeoMultiPolygon -> geometry(type = "MultiPolygon", coordinates = coordinates())
    }

private fun GeoMultiPolygon.coordinates(): JsonArray = JsonArray(polygons.map { it.coordinates() })

private fun geometry(type: String, coordinates: JsonArray): JsonObject =
    buildJsonObject {
        put(key = "type", value = type)
        put(key = "coordinates", element = coordinates)
    }

private fun GeoPolygon.coordinates(): JsonArray = JsonArray(rings.map { ring -> JsonArray(ring.map { it.position() }) })

internal fun GeoPoint.position(): JsonArray = JsonArray(listOf(JsonPrimitive(longitude), JsonPrimitive(latitude)))
