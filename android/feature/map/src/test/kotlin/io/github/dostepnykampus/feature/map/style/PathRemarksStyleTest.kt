/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.designsystem.MapaPochylnia
import io.github.dostepnykampus.core.geo.halfwayAlong
import io.github.dostepnykampus.core.map.style.RAMP_SIGNS_LAYER
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_DP
import io.github.dostepnykampus.core.map.style.REMARKS_SOURCE
import io.github.dostepnykampus.core.map.style.REMARK_SIGNS_LAYER
import io.github.dostepnykampus.core.map.style.REMARK_SIGN_IMAGE
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import io.github.dostepnykampus.feature.map.path.withPaths
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Znak „Uwaga na ścieżce” na mapie V1: w połowie odcinka z uwagą, nad pochylniami, w rozmiarach jej znaku. */
class PathRemarksStyleTest {
    private val network = PathNetwork(paths = listOf(WITH_REMARK, BLANK_REMARK, NO_REMARK), ramps = emptyList())
    private val data = campusMapData(styleCatalog()).withPaths(network)
    private val style = Json.parseToJsonElement(campusMapStyle(data, data.selection(), styleColors())).jsonObject
    private val ids = style.getValue("layers").jsonArray.map { it.jsonObject.text("id") }

    /**
     * Znak leży nad ścieżką i pochylnią, a pod znakami wejść i barier oraz symbolami budynków.
     *
     * Wymagania: US1.4
     */
    @Test
    fun drawsRemarksAboveRamps() {
        val remarks = ids.indexOf(REMARK_SIGNS_LAYER)
        assertTrue(ids.indexOf(RAMP_SIGNS_LAYER) < remarks, "znak uwagi nad znakiem pochylni: $ids")
        val above = listOf(ENTRANCES_LAYER, BARRIER_WORDS_LAYER, BARRIERS_LAYER, LABELS_LAYER)
        above.forEach { assertTrue(remarks < ids.indexOf(it), "znak uwagi pod warstwą $it: $ids") }
    }

    /**
     * Znak rysuje się zawsze od powiększenia znaku pochylni i ma jego rozmiary, bez słowa obok.
     *
     * Wymagania: US1.4, NFR-16, NFR-21
     */
    @Test
    fun sizesSignLikeRamp() {
        val signs = style.layerById(REMARK_SIGNS_LAYER)
        assertEquals(MapaPochylnia.odPowiekszenia, signs.getValue("minzoom").jsonPrimitive.double, "od powiększenia")
        assertEquals(REMARKS_SOURCE, signs.text("source"), "źródło uwag")
        val layout = signs.obj("layout")
        assertEquals(REMARK_SIGN_IMAGE, layout.text("icon-image"), "obraz znaku")
        assertEquals("true", layout.getValue("icon-allow-overlap").toString(), "znak zawsze widoczny")
        val size = layout.getValue("icon-size").jsonArray.drop(SIZE_HEAD)
        val scales = size.map { it.jsonPrimitive.double }.chunked(2) { (zoom, scale) -> zoom to scale }
        val expected = MapaPochylnia.znakDp.map { it.zoom to it.dp / RAMP_SIGN_DP }
        assertEquals(expected, scales, "bok znaku jak znak pochylni")
    }

    /**
     * Źródło ma punkt w połowie długości tylko odcinka z uwagą; uwaga z samych spacji to brak uwagi.
     *
     * Wymagania: US1.4
     */
    @Test
    fun putsHalfwayOfRemarkedPath() {
        val source = Json.parseToJsonElement(data.sourceTexts().getValue(REMARKS_SOURCE)).jsonObject
        val feature =
            source
                .getValue("features")
                .jsonArray
                .single()
                .jsonObject
        assertEquals(WITH_REMARK.id, feature.obj("properties").text("id"), "identyfikator odcinka")
        val coordinates = feature.obj("geometry").getValue("coordinates").jsonArray
        val (longitude, latitude) = coordinates.map { it.jsonPrimitive.double }
        assertEquals(halfwayAlong(WITH_REMARK.line), GeoPoint(longitude = longitude, latitude = latitude), "połowa")
    }

    private fun JsonObject.obj(key: String): JsonObject = getValue(key).jsonObject

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    private companion object {
        const val SIZE_HEAD = 3
        val LINE = listOf(GeoPoint(longitude = 0.1, latitude = 0.1), GeoPoint(longitude = 0.1, latitude = 0.2))
        val WITH_REMARK = AccessiblePath(id = "s-1", line = LINE, remarks = "Na ścieżkę wystaje krzak")
        val BLANK_REMARK = AccessiblePath(id = "s-2", line = LINE, remarks = "  ")
        val NO_REMARK = AccessiblePath(id = "s-3", line = LINE)
    }
}
