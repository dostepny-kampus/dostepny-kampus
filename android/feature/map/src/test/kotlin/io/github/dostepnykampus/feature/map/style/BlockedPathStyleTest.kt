/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.designsystem.MapaSciezka
import io.github.dostepnykampus.core.map.style.PATHS_SOURCE
import io.github.dostepnykampus.core.map.style.PATH_BLOCKED
import io.github.dostepnykampus.core.map.style.PATH_BLOCKED_LAYER
import io.github.dostepnykampus.core.map.style.PATH_INSIDE_LAYER
import io.github.dostepnykampus.core.map.style.PathColors
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import io.github.dostepnykampus.feature.map.path.withPaths
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Odcinek ścieżki dostosowanej z przyjętą „Blokadą” na mapie V1: poprzeczne kreski `tusz` na wnętrzu. */
class BlockedPathStyleTest {
    private val colors = styleColors().copy(path = PathColors(edge = "#3D7C88", inside = "#EFE2C4", blocked = TUSZ))
    private val network = PathNetwork(paths = listOf(path(BLOCKED), path(FREE)), ramps = emptyList())
    private val data = campusMapData(styleCatalog()).withPaths(network, blocked = setOf(BLOCKED))
    private val style = Json.parseToJsonElement(campusMapStyle(data, data.selection(), colors)).jsonObject

    /**
     * Kreski leżą zaraz nad wnętrzem, tylko na odcinkach z właściwością zablokowania, w barwie `tusz`, w szerokości
     * wnętrza i z kreską i przerwą z tokenów, bez zaokrągleń końców kresek.
     * Scenariusz (częściowo): przegladanie-mapy.feature: Odcinek ścieżki z przyjętą blokadą wygląda inaczej, a arkusz
     *   bariery mówi o ścieżce
     *
     * Wymagania: US1.3, US1.4, NFR-16, NFR-21
     */
    @Test
    fun dashesBlockedPathInside() {
        val ids =
            style
                .getValue("layers")
                .jsonArray
                .map { it.jsonObject.getValue("id").jsonPrimitive.content }
        assertEquals(ids.indexOf(PATH_INSIDE_LAYER) + 1, ids.indexOf(PATH_BLOCKED_LAYER), "kreski nad wnętrzem: $ids")
        val layer = style.layerById(PATH_BLOCKED_LAYER)
        assertEquals("\"$PATHS_SOURCE\"", layer.getValue("source").toString(), "źródło ścieżek")
        val filter = """["==",["get","$PATH_BLOCKED"],true]"""
        assertEquals(filter, layer.getValue("filter").toString(), "tylko odcinki zablokowane")
        assertEquals("\"$TUSZ\"", layer.paintText("line-color"), "barwa tusz")
        val dashes = "[${MapaSciezka.kreskaSzerokosci},${MapaSciezka.przerwaSzerokosci}]"
        assertEquals(dashes, layer.paintText("line-dasharray"), "kreska i przerwa z tokenów")
        val inside = style.layerById(PATH_INSIDE_LAYER)
        assertEquals(inside.paintText("line-width"), layer.paintText("line-width"), "szerokość wnętrza")
        val layout = layer.getValue("layout").jsonObject
        assertEquals("\"butt\"", layout.getValue("line-cap").toString(), "płaskie końce kresek")
    }

    /** Tylko odcinek z „Blokadą” ma w źródle właściwość zablokowania równą prawdzie. Wymagania: US1.3, US1.4 */
    @Test
    fun marksOnlyBlockedPathInSource() {
        val source = Json.parseToJsonElement(data.sourceTexts().getValue(PATHS_SOURCE)).jsonObject
        val properties = source.getValue("features").jsonArray.map { it.jsonObject.getValue("properties").jsonObject }
        val blocked = properties.associate(::blockedOf)
        assertEquals(mapOf(BLOCKED to "true", FREE to "false"), blocked, "zablokowany tylko odcinek z Blokadą")
    }

    private fun blockedOf(properties: JsonObject): Pair<String, String> =
        properties.getValue("id").jsonPrimitive.content to properties.getValue(PATH_BLOCKED).toString()

    private fun path(id: String): AccessiblePath =
        AccessiblePath(id = id, line = listOf(GeoPoint(longitude = 0.1, latitude = 0.1), GeoPoint(0.2, 0.2)))

    private companion object {
        const val TUSZ = "#181C1D"
        const val BLOCKED = "zablokowany"
        const val FREE = "wolny"
    }
}
