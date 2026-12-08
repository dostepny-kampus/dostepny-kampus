/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.style

import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Punkty mapy w ramce R1: źródło znaków, stan wybrany i kamera obejmująca punkty. Wymagania: NFR-17, NFR-18 */
class FramePointsTest {
    private val first =
        FramePoint(
            id = "a",
            location = GeoPoint(longitude = 17.05, latitude = 51.10),
            image = "znak_a",
            name = "Punkt A",
        )

    private val second =
        FramePoint(
            id = "b",
            location = GeoPoint(longitude = 17.07, latitude = 51.11),
            image = "znak_b",
            name = "Punkt B",
        )

    /** Każdy punkt jest obiektem źródła z identyfikatorem, obrazem i położeniem. Wymagania: NFR-18 */
    @Test
    fun putsPointsInSource() {
        val features = framePointsSource(listOf(first, second), selected = null).features()

        assertEquals(listOf("a", "b"), features.map { it.property(FRAME_POINT_ID) }, "identyfikatory punktów")
        assertEquals(listOf("znak_a", "znak_b"), features.map { it.property("obraz") }, "obrazy znaków")
        val point =
            features
                .first()
                .getValue("geometry")
                .jsonObject
                .getValue("coordinates")
                .jsonArray
        assertEquals(listOf(17.05, 51.10), point.map { it.jsonPrimitive.content.toDouble() }, "długość i szerokość")
    }

    /** Tylko punkt o identyfikatorze wybranym ma stan wybrany. Wymagania: NFR-17 */
    @Test
    fun marksSelectedPoint() {
        val features = framePointsSource(listOf(first, second), selected = "b").features()

        val selected =
            features.map { feature ->
                feature
                    .properties()
                    .getValue("wybrany")
                    .jsonPrimitive
                    .boolean
            }
        assertEquals(listOf(false, true), selected, "stan wybrany punktów")
    }

    /** Kamera obejmuje wszystkie punkty, a bez punktów nie ma prostokąta. Wymagania: NFR-17 */
    @Test
    fun boundsCoverAllPoints() {
        assertEquals(
            CampusBounds(west = 17.05, south = 51.10, east = 17.07, north = 51.11),
            framePointsBounds(listOf(second, first)),
            "prostokąt punktów",
        )
        assertNull(framePointsBounds(emptyList()), "prostokąt bez punktów")
    }

    /** Jeden punkt leży pośrodku w powiększeniu 17, a dwa odległe oddalają kamerę, by oba weszły w ramkę. */
    @Test
    fun cameraFitsPoints() {
        assertEquals(MapCamera(first.location, 17.0), framePointsCamera(listOf(first)), "jeden punkt")
        val far = first.copy(location = GeoPoint(longitude = 17.07, latitude = 51.10))
        val wide = framePointsCamera(listOf(first, far))
        val camera = requireNotNull(wide) { "kamera dla dwóch punktów" }
        assertEquals(17.06, camera.center.longitude, 1e-9, "środek między punktami")
        assertEquals(12.78, camera.zoom, 0.01, "oddalenie dla 0,02 stopnia w świecie 512 dp")
        assertNull(framePointsCamera(emptyList()), "kamera bez punktów")
    }

    /** Znak stoi na punkcie dolną krawędzią, żeby jego ostrze wskazywało zgłoszenie. Wymagania: US10.4 */
    @Test
    fun anchorsSignAtBottom() {
        val layout = framePointsLayer().getValue("layout").jsonObject
        assertEquals("bottom", layout.getValue("icon-anchor").jsonPrimitive.content, "kotwica znaku")
    }

    private fun JsonObject.features() =
        getValue("data")
            .jsonObject
            .getValue("features")
            .jsonArray
            .map { it.jsonObject }

    private fun JsonObject.properties() = getValue("properties").jsonObject

    private fun JsonObject.property(name: String) = properties().getValue(name).jsonPrimitive.content
}
