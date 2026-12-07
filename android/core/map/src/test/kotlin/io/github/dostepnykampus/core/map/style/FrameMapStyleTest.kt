/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.style

import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Styl mapy w ramce R1: podkład, ścieżki i budynki jak na V1, a znaki punktów na wierzchu. Wymagania: NFR-16 */
class FrameMapStyleTest {
    private val empty =
        buildJsonObject {
            put(key = "type", value = "FeatureCollection")
            put(key = "features", element = JsonArray(emptyList()))
        }

    private val point =
        FramePoint(
            id = "a",
            location = GeoPoint(longitude = 17.05, latitude = 51.10),
            image = "znak",
            name = "Punkt",
        )

    private val data = FrameData(buildings = empty, paths = empty, points = listOf(point), selected = "a")

    /** Znaki punktów leżą nad budynkami, a budynki nad ścieżkami. Wymagania: NFR-16 */
    @Test
    fun drawsPointsOnTop() {
        val ids = style(colors(basemap = null)).layerIds()

        assertEquals(FRAME_POINTS_LAYER, ids.last(), "warstwa na wierzchu")
        assertTrue(ids.indexOf(PATH_EDGE_LAYER) < ids.indexOf(FRAME_BUILDINGS_LAYER), "ścieżki pod budynkami")
        assertTrue(ids.indexOf(FRAME_BUILDINGS_LAYER) < ids.indexOf(FRAME_OUTLINES_LAYER), "obrys nad wypełnieniem")
    }

    /** Mapa w ramce ma te same warstwy ścieżek co mapa V1. Wymagania: US1.4 */
    @Test
    fun drawsCampusPathLayers() {
        val colors = colors(basemap = null)
        val layers = style(colors).getValue("layers").jsonArray

        assertTrue(layers.containsAll(pathLayers(colors.path)), "warstwy ścieżek mapy V1")
    }

    /** Bez barw podkładu mapa nie ma warstw podkładu ani czcionek z sieci. Wymagania: NFR-39 */
    @Test
    fun skipsBasemapOffline() {
        val style = style(colors(basemap = null))

        assertFalse("glyphs" in style, "czcionki podkładu bez podkładu")
        assertEquals(1, style.layerIds().count { it == "lad" }, "tło lądu")
    }

    /** Z barwami podkładu mapa ma warstwy podkładu pod budynkami. Wymagania: NFR-10 */
    @Test
    fun drawsBasemapOnline() {
        val ids = style(colors(basemap = BASEMAP_COLORS)).layerIds()

        val basemap = ids.indexOfFirst { it in BASEMAP_LAYERS }
        assertTrue(basemap in 1 until ids.indexOf(FRAME_BUILDINGS_LAYER), "podkład pod budynkami")
    }

    /** Źródło punktów niesie punkt wybrany. Wymagania: NFR-17 */
    @Test
    fun carriesSelectedPoint() {
        val features =
            style(colors(basemap = null))
                .getValue("sources")
                .jsonObject
                .getValue(FRAME_POINTS_SOURCE)
                .jsonObject
                .getValue("data")
                .jsonObject
                .getValue("features")
                .jsonArray

        assertEquals(
            "true",
            features
                .single()
                .jsonObject
                .getValue("properties")
                .jsonObject
                .getValue("wybrany")
                .jsonPrimitive
                .content,
            "stan wybrany punktu",
        )
    }

    private fun style(colors: FrameColors): JsonObject = frameMapStyle(colors = colors, data = data)

    private fun JsonObject.layerIds(): List<String> =
        getValue("layers").jsonArray.map { layer ->
            layer
                .jsonObject
                .getValue("id")
                .jsonPrimitive
                .content
        }

    private fun colors(basemap: BasemapColors?): FrameColors =
        FrameColors(
            land = "#F5F1E8",
            building = "#D9CFC1",
            buildingOutline = "#5C5346",
            path = PathColors(edge = "#5C5346", inside = "#F5F1E8", blocked = "#1A1A1A"),
            basemap = basemap,
            labelSize = 14.0,
        )

    private companion object {
        val BASEMAP_COLORS =
            BasemapColors(
                green = "#C8E6C9",
                water = "#AEDFF7",
                road = "#FFFFFF",
                roadCasing = "#CCCCCC",
                rail = "#999999",
                path = "#EEEEEE",
                building = "#DDDDDD",
                buildingOutline = "#BBBBBB",
                streetName = "#333333",
                waterName = "#1565C0",
                districtName = "#555555",
                halo = "#FFFFFF",
            )
    }
}
