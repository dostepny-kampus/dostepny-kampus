/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import io.github.dostepnykampus.core.geo.toPosition
import io.github.dostepnykampus.core.map.style.REMARK_AT_RAMP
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
 * jako punkty GeoJSON i znaki uwag z [remarks] jako punkty z właściwością [REMARK_AT_RAMP], każde z właściwością
 * [PATH_ID]. Pochylnię z uwagą rysuje jej znak uwagi, więc nie ma jej wśród pochylni.
 *
 * Wymagania: US1.4
 */
fun CampusMapData.withPaths(network: PathNetwork): CampusMapData {
    val paths = network.paths.map { Feature(LineString(it.line.map { point -> point.toPosition() }), idOf(it.id)) }
    val signs = network.remarks()
    val noted = signs.filter(PathRemark::atRamp).map(PathRemark::location).toSet()
    val ramps =
        network.ramps
            .filterNot { it.location in noted }
            .map { Feature(Point(it.location.toPosition()), idOf(it.id)) }
    val remarks =
        signs.map {
            val properties = JsonObject(idOf(it.id) + (REMARK_AT_RAMP to JsonPrimitive(it.atRamp)))
            Feature(Point(it.location.toPosition()), properties)
        }
    return copy(
        paths = featureCollection(paths),
        ramps = featureCollection(ramps),
        remarks = featureCollection(remarks),
    )
}

private fun idOf(id: String) = buildJsonObject { put(key = PATH_ID, value = id) }
