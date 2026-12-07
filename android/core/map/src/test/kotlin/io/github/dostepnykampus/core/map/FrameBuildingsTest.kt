/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map

import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Kontury budynków jako GeoJSON dla mapy w ramce. Wymagania: NFR-53 */
class FrameBuildingsTest {
    private val ring =
        listOf(
            GeoPoint(longitude = 17.05, latitude = 51.10),
            GeoPoint(longitude = 17.06, latitude = 51.10),
            GeoPoint(longitude = 17.06, latitude = 51.11),
            GeoPoint(longitude = 17.05, latitude = 51.10),
        )

    /** Wielokąt i wielokąt złożony stają się obiektami zbioru z typem geometrii. Wymagania: NFR-53 */
    @Test
    fun outlinesBecomeFeatures() {
        val polygon = GeoPolygon(listOf(ring))
        val features = frameBuildings(listOf(polygon, GeoMultiPolygon(listOf(polygon)))).features()
        val types = features.map { it.geometry("type").jsonPrimitive.content }
        assertEquals(listOf("Polygon", "MultiPolygon"), types, "typ geometrii każdego konturu")
    }

    /** Współrzędne idą w kolejności długość, szerokość. Wymagania: NFR-53 */
    @Test
    fun writesLongitudeFirst() {
        val feature = frameBuildings(listOf(GeoPolygon(listOf(ring)))).features().single()
        val firstRing = feature.geometry("coordinates").jsonArray[0].jsonArray
        val first = firstRing[0].jsonArray.map { it.jsonPrimitive.content.toDouble() }
        assertEquals(listOf(17.05, 51.10), first, "pierwszy punkt jako długość, szerokość")
    }

    private fun JsonElement.features() = jsonObject.getValue("features").jsonArray.map { it.jsonObject }

    private fun Map<String, JsonElement>.geometry(key: String) = getValue("geometry").jsonObject.getValue(key)
}
