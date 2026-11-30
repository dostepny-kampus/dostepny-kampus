/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.geo

import io.github.dostepnykampus.core.model.GeoArea
import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.geom.Point
import org.locationtech.jts.geom.Polygon

private val FACTORY = GeometryFactory()

/**
 * Kontur jako geometria JTS w stopniach, jak `geometry` w PostGIS: x to długość pomnożona przez [scale], y to
 * szerokość. Predykaty JTS (`covers`, `contains`, `intersects`) są dokładne dla współrzędnych `Double`.
 *
 * @param scale mnożnik długości geograficznej; 1 zostawia stopnie bez zmian
 * @throws IllegalArgumentException gdy pierścień nie jest zamknięty albo ma od 1 do 3 punktów
 */
internal fun GeoArea.toJts(scale: Double = 1.0): Geometry =
    when (this) {
        is GeoPolygon -> toJts(scale)
        is GeoMultiPolygon -> FACTORY.createMultiPolygon(polygons.map { it.toJts(scale) }.toTypedArray())
    }

/**
 * Wielokąt jako wielokąt JTS: pierwszy pierścień to granica zewnętrzna, kolejne to otwory.
 *
 * @param scale mnożnik długości geograficznej; 1 zostawia stopnie bez zmian
 * @throws IllegalArgumentException gdy pierścień nie jest zamknięty albo ma od 1 do 3 punktów
 */
internal fun GeoPolygon.toJts(scale: Double = 1.0): Polygon {
    val jtsRings = rings.map { ring -> FACTORY.createLinearRing(ring.map { it.toCoordinate(scale) }.toTypedArray()) }
    return FACTORY.createPolygon(jtsRings.first(), jtsRings.drop(1).toTypedArray())
}

/** Punkt jako punkt JTS w stopniach: x to długość, y to szerokość. */
internal fun GeoPoint.toJts(): Point = FACTORY.createPoint(toCoordinate(scale = 1.0))

/** Czy [point] leży wewnątrz konturu albo na jego krawędzi, także otworu, jak `ST_Covers`. */
internal fun GeoArea.covers(point: GeoPoint): Boolean = toJts().covers(point.toJts())

/** Czy [point] leży ściśle wewnątrz konturu, bez krawędzi i otworów, jak `ST_Contains`. */
internal fun GeoArea.containsStrictly(point: GeoPoint): Boolean = toJts().contains(point.toJts())

private fun GeoPoint.toCoordinate(scale: Double): Coordinate = Coordinate(longitude * scale, latitude)
