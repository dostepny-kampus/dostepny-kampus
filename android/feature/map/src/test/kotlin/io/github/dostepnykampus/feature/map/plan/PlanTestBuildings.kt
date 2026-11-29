/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.plan

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building

/** Budynek [symbol] o kwadratowym obrysie, którego zachodnia krawędź leży na długości [west], przy szerokości 51°. */
internal fun square(symbol: String, west: Double): Building {
    val east = west + 0.0005
    val ring = listOf(west to 51.0, east to 51.0, east to 51.0003, west to 51.0003, west to 51.0)
    val outline = GeoPolygon(listOf(ring.map { (lon, lat) -> GeoPoint(longitude = lon, latitude = lat) }))
    return Building(symbol = symbol, name = null, outline = outline)
}
