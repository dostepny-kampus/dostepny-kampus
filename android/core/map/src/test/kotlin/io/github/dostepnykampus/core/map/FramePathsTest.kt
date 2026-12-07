/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map

import io.github.dostepnykampus.core.map.style.PATH_BLOCKED
import io.github.dostepnykampus.core.map.style.PATH_ID
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Odcinki ścieżek dostosowanych jako GeoJSON dla warstw ścieżek. Wymagania: US1.4, US1.3 */
class FramePathsTest {
    private val line =
        listOf(GeoPoint(longitude = 17.05, latitude = 51.10), GeoPoint(longitude = 17.06, latitude = 51.11))
    private val network =
        PathNetwork(paths = listOf(AccessiblePath("s1", line), AccessiblePath("s2", line)), ramps = emptyList())

    /** Każdy odcinek to linia z identyfikatorem i znacznikiem blokady. Wymagania: US1.3, US1.4 */
    @Test
    fun pathsBecomeLines() {
        val features = framePaths(network, blocked = setOf("s2")).features()
        val described = features.map { it.properties(PATH_ID) to it.properties(PATH_BLOCKED) }
        assertEquals(listOf("s1" to "false", "s2" to "true"), described, "identyfikator i blokada odcinka")
        assertEquals(listOf("LineString"), features.map { it.geometry("type") }.distinct(), "typ geometrii")
    }

    /** Współrzędne idą w kolejności długość, szerokość. Wymagania: US1.4 */
    @Test
    fun writesLongitudeFirst() {
        val geometry = framePaths(network).features().first().part("geometry")
        val coordinates = geometry.getValue("coordinates").jsonArray
        val point = coordinates.first().jsonArray.map { it.jsonPrimitive.content.toDouble() }
        assertEquals(listOf(17.05, 51.10), point, "pierwszy punkt jako długość, szerokość")
    }

    private fun JsonElement.features(): List<JsonObject> =
        jsonObject.getValue("features").jsonArray.map { it.jsonObject }

    private fun JsonObject.part(name: String): JsonObject = getValue(name).jsonObject

    private fun JsonObject.properties(key: String) = part("properties").getValue(key).jsonPrimitive.content

    private fun JsonObject.geometry(key: String) = part("geometry").getValue(key).jsonPrimitive.content
}
