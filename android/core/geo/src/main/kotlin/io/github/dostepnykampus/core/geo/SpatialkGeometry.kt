/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.geo

import io.github.dostepnykampus.core.model.GeoArea
import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.MultiPolygon
import org.maplibre.spatialk.geojson.Polygon
import org.maplibre.spatialk.geojson.PolygonGeometry
import org.maplibre.spatialk.geojson.Position
import org.maplibre.spatialk.turf.measurement.distance
import org.maplibre.spatialk.turf.measurement.length
import org.maplibre.spatialk.turf.measurement.locateAlong
import org.maplibre.spatialk.turf.misc.nearestPointTo
import org.maplibre.spatialk.units.International
import kotlin.math.roundToInt

private const val ROUNDING_METERS = 5

/** Punkt modelu jako pozycja GeoJSON spatialk: długość, potem szerokość. */
public fun GeoPoint.toPosition(): Position = Position(longitude = longitude, latitude = latitude)

/** Odległość w metrach na ziemi w linii prostej do [other]; obliczenia wykonuje Turf. */
public fun GeoPoint.metersTo(other: GeoPoint): Double =
    distance(from = toPosition(), to = other.toPosition()).toDouble(International.Meters)

/**
 * Odległość do [other] w linii prostej do pokazania osobie: zaokrąglona do 5 m, najmniej 5 m.
 *
 * Wymagania: US3.3, US18.2
 */
public fun GeoPoint.roundedMetersTo(other: GeoPoint): Int =
    (metersTo(other) / ROUNDING_METERS).roundToInt().coerceAtLeast(1) * ROUNDING_METERS

/**
 * Odległość od tego punktu do najbliższego punktu linii [line] w metrach; [line] ma co najmniej dwa punkty.
 *
 * Wymagania: US1.4
 */
public fun GeoPoint.metersToLine(line: List<GeoPoint>): Double {
    val nearest = LineString(line.map(GeoPoint::toPosition)).nearestPointTo(toPosition())
    return nearest.properties.distance.toDouble(International.Meters)
}

/**
 * Punkt w połowie długości linii [line] liczonej po linii na ziemi (Turf `length` i `along`), więc leży na linii, a nie
 * w środku jej obwiedni. Linia ma co najmniej dwa punkty.
 *
 * Wymagania: US1.4
 */
public fun halfwayAlong(line: List<GeoPoint>): GeoPoint {
    val positions = LineString(line.map(GeoPoint::toPosition))
    val point = positions.locateAlong(positions.length() / 2.0).coordinates
    return GeoPoint(longitude = point.longitude, latitude = point.latitude)
}

/** Kontur modelu jako geometria spatialk: `Polygon` albo `MultiPolygon`. */
public fun GeoArea.toGeometry(): PolygonGeometry =
    when (this) {
        is GeoPolygon -> Polygon(positions(this))
        is GeoMultiPolygon -> MultiPolygon(polygons.map(::positions))
    }

/** Wszystkie pierścienie konturu, także otwory i pierścienie części wielokąta złożonego. */
public fun GeoArea.allRings(): List<List<GeoPoint>> =
    when (this) {
        is GeoPolygon -> rings
        is GeoMultiPolygon -> polygons.flatMap(GeoPolygon::rings)
    }

/** Odległość w metrach na ziemi od [point] do najbliższej krawędzi konturu, także krawędzi otworu (Turf). */
internal fun GeoArea.edgeDistanceMeters(point: GeoPoint): Double {
    val position = point.toPosition()
    return allRings().minOf { ring ->
        distance(position, LineString(ring.map(GeoPoint::toPosition))).toDouble(International.Meters)
    }
}

private fun positions(polygon: GeoPolygon): List<List<Position>> =
    polygon.rings.map { ring -> ring.map(GeoPoint::toPosition) }
