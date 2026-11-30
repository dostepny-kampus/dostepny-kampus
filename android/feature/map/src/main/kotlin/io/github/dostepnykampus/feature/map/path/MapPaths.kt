/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import io.github.dostepnykampus.core.geo.halfwayAlong
import io.github.dostepnykampus.core.geo.toPosition
import io.github.dostepnykampus.core.map.style.PATH_BLOCKED
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.featureCollection
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point

/** Właściwość linii ścieżki i punktu pochylni z identyfikatorem z danych PWr. */
const val PATH_ID = "id"

/**
 * Dane mapy z siecią [network] zamiast poprzedniej: odcinki ścieżek dostosowanych jako linie GeoJSON, pochylnie
 * jako punkty GeoJSON i uwagi odcinków jako punkty w połowie długości odcinka, każde z właściwością [PATH_ID].
 * Uwaga z samych spacji to brak uwagi. Odcinki o identyfikatorach z [blocked] mają właściwość [PATH_BLOCKED] równą
 * prawdzie.
 *
 * Wymagania: US1.4, US1.3
 */
fun CampusMapData.withPaths(network: PathNetwork, blocked: Set<String> = emptySet()): CampusMapData {
    val paths =
        network.paths.map { path ->
            val properties = JsonObject(idOf(path.id) + (PATH_BLOCKED to JsonPrimitive(path.id in blocked)))
            Feature(LineString(path.line.map { point -> point.toPosition() }), properties)
        }
    val ramps = network.ramps.map { Feature(Point(it.location.toPosition()), idOf(it.id)) }
    val remarks =
        network.paths
            .filterNot { it.remarks.isNullOrBlank() }
            .map { Feature(Point(halfwayAlong(it.line).toPosition()), idOf(it.id)) }
    return copy(
        paths = featureCollection(paths),
        ramps = featureCollection(ramps),
        remarks = featureCollection(remarks),
    )
}

private fun idOf(id: String) = buildJsonObject { put(key = PATH_ID, value = id) }
