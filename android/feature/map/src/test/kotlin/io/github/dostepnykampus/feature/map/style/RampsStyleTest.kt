/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.designsystem.MapaPochylnia
import io.github.dostepnykampus.core.map.style.PATH_INSIDE_LAYER
import io.github.dostepnykampus.core.map.style.RAMPS_SOURCE
import io.github.dostepnykampus.core.map.style.RAMP_SIGNS_LAYER
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_DP
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_IMAGE
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import io.github.dostepnykampus.feature.map.path.withPaths
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Pochylnie na mapie V1: znak nad ścieżkami, bez słowa, z rozmiarami i progami z tokenów. */
class RampsStyleTest {
    private val data = campusMapData(styleCatalog()).withPaths(PathNetwork(paths = emptyList(), ramps = listOf(RAMP)))
    private val style = Json.parseToJsonElement(campusMapStyle(data, data.selection(), styleColors())).jsonObject
    private val ids = style.array("layers").map { it.jsonObject.text("id") }

    /**
     * Znak leży nad ścieżkami, a pod znakami wejść i barier oraz symbolami budynków; to jedyna warstwa pochylni, bez
     * słowa „Pochylnia”.
     * Scenariusz (częściowo): przegladanie-mapy.feature: Mapa pokazuje wejścia i ścieżki, a legenda objaśnia znaki
     *   słowem
     *
     * Wymagania: US1.4
     */
    @Test
    fun drawsRampsBetweenPathsAndSigns() {
        val signs = ids.indexOf(RAMP_SIGNS_LAYER)
        assertTrue(ids.indexOf(PATH_INSIDE_LAYER) < signs, "znak pochylni nad ścieżką: $ids")
        val layers = style.array("layers").map { it.jsonObject }
        val ramps = layers.filter { "source" in it && it.text("source") == RAMPS_SOURCE }.map { it.text("id") }
        assertEquals(listOf(RAMP_SIGNS_LAYER), ramps, "sam znak pochylni, bez warstwy słowa")
        val above = listOf(ENTRANCES_LAYER, BARRIERS_LAYER, LABELS_LAYER)
        above.forEach { assertTrue(signs < ids.indexOf(it), "znak pochylni pod warstwą $it: $ids") }
    }

    /**
     * Znak rysuje się od powiększenia z tokenu, także na innych znakach, i rośnie z 22 do 30 dp.
     *
     * Wymagania: US1.4, NFR-16, NFR-21
     */
    @Test
    fun growsSignFromTokenZoom() {
        val signs = style.layerById(RAMP_SIGNS_LAYER)
        assertEquals(MapaPochylnia.odPowiekszenia, signs.getValue("minzoom").jsonPrimitive.double, "od powiększenia")
        assertEquals(RAMPS_SOURCE, signs.text("source"), "źródło pochylni")
        val layout = signs.obj("layout")
        assertEquals(RAMP_SIGN_IMAGE, layout.text("icon-image"), "obraz znaku")
        assertEquals("true", layout.getValue("icon-allow-overlap").toString(), "znak zawsze widoczny")
        val size = layout.array("icon-size").drop(SIZE_HEAD)
        val scales = size.map { it.jsonPrimitive.double }.chunked(2) { (zoom, scale) -> zoom to scale }
        val expected = STOPS.map { (zoom, dp) -> zoom to dp / RAMP_SIGN_DP }
        assertEquals(expected, scales, "bok znaku 22 dp przy 16,25 i 30 dp przy 17,5 względem obrazu")
    }

    /**
     * Wiersz: znak pochylni jest celem dotyku, w kolejności zaraz po znaku uwagi na ścieżce, a przed salą.
     *
     * Wymagania: US1.4, NFR-17
     */
    @Test
    fun touchesRampAfterRemark() {
        assertEquals(RAMP_SIGNS_LAYER, TouchSign.RAMP.layer, "warstwa dotyku pochylni")
        val order = TouchSign.entries
        assertEquals(order.indexOf(TouchSign.REMARK) + 1, order.indexOf(TouchSign.RAMP), "pochylnia po uwadze")
        assertTrue(order.indexOf(TouchSign.RAMP) < order.indexOf(TouchSign.ROOM), "pochylnia przed salą")
    }

    /** Pochylnia trafia do źródła [RAMPS_SOURCE] jako punkt z identyfikatorem. Wymagania: US1.4 */
    @Test
    fun putsRampsIntoSource() {
        val source = Json.parseToJsonElement(data.sourceTexts().getValue(RAMPS_SOURCE)).jsonObject
        val features = source.array("features")
        val feature = features.single().jsonObject
        assertEquals("Point", feature.obj("geometry").text("type"), "punkt")
        assertEquals(RAMP.id, feature.obj("properties").text("id"), "identyfikator pochylni")
    }

    private companion object {
        const val SIZE_HEAD = 3
        val STOPS = listOf(16.25 to 22.0, 17.5 to 30.0)
        val RAMP = Ramp(id = "r-1", location = GeoPoint(longitude = 0.1, latitude = 0.1))
    }
}
