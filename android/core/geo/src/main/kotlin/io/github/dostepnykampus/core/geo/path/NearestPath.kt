/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.geo.path

import io.github.dostepnykampus.core.geo.toPosition
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.turf.measurement.distance
import org.maplibre.spatialk.units.International

/** Największa odległość punktu od odcinka ścieżki dostosowanej, przy której punkt należy do odcinka. */
public const val PATH_REACH_METERS: Double = 5.0

/**
 * Odcinek z [paths] najbliższy [point], gdy leży nie dalej niż [PATH_REACH_METERS]; z kilku równie bliskich pierwszy
 * według kolejności [paths]. Odległość do linii odcinka liczy Turf.
 *
 * Wymagania: US1.3, US1.4, NFR-19
 *
 * @return odcinek albo `null`, gdy żaden nie leży dość blisko
 */
public fun nearestPath(point: GeoPoint, paths: List<AccessiblePath>): AccessiblePath? {
    val position = point.toPosition()
    val meters = { path: AccessiblePath ->
        distance(position, LineString(path.line.map(GeoPoint::toPosition))).toDouble(International.Meters)
    }
    return paths.minByOrNull(meters)?.takeIf { meters(it) <= PATH_REACH_METERS }
}
