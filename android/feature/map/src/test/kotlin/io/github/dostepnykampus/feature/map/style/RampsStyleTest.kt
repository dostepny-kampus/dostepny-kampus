/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.designsystem.MapaPochylnia
import io.github.dostepnykampus.core.map.style.BESIDE_SIGN
import io.github.dostepnykampus.core.map.style.PATH_INSIDE_LAYER
import io.github.dostepnykampus.core.map.style.RAMPS_SOURCE
import io.github.dostepnykampus.core.map.style.RAMP_SIGNS_LAYER
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_DP
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_IMAGE
import io.github.dostepnykampus.core.map.style.RAMP_WORDS_LAYER
import io.github.dostepnykampus.core.map.style.RAMP_WORD_IMAGE
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp
import io.github.dostepnykampus.feature.map.camera.TouchSign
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Pochylnie na mapie V1: znak nad ścieżkami i słowo obok niego, z rozmiarami i progami z tokenów. */
class RampsStyleTest {
    private val data = campusMapData(styleCatalog()).withPaths(PathNetwork(paths = emptyList(), ramps = listOf(RAMP)))
    private val style = Json.parseToJsonElement(campusMapStyle(data, data.selection(), styleColors())).jsonObject
    private val ids = style.getValue("layers").jsonArray.map { it.jsonObject.text("id") }

    /**
     * Znak i słowo leżą nad ścieżkami, a pod znakami wejść i barier oraz symbolami budynków.
     * Scenariusz (częściowo): przegladanie-mapy.feature: Mapa pokazuje wejścia i ścieżki, a legenda objaśnia znaki
     *   słowem
     *
     * Wymagania: US1.4
     */
    @Test
    fun drawsRampsBetweenPathsAndSigns() {
        val words = ids.indexOf(RAMP_WORDS_LAYER)
        val signs = ids.indexOf(RAMP_SIGNS_LAYER)
        assertTrue(ids.indexOf(PATH_INSIDE_LAYER) < words, "słowo pochylni nad ścieżką: $ids")
        assertEquals(words + 1, signs, "znak pochylni zaraz nad jej słowem: $ids")
        val above = listOf(ENTRANCES_LAYER, BARRIER_WORDS_LAYER, BARRIERS_LAYER, LABELS_LAYER)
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
        val size = layout.getValue("icon-size").jsonArray.drop(SIZE_HEAD)
        val scales = size.map { it.jsonPrimitive.double }.chunked(2) { (zoom, scale) -> zoom to scale }
        val expected = STOPS.map { (zoom, dp) -> zoom to dp / RAMP_SIGN_DP }
        assertEquals(expected, scales, "bok znaku 22 dp przy 16,25 i 30 dp przy 17,5 względem obrazu")
    }

    /** Słowo „Pochylnia” od powiększenia 17,5, tylko gdy mieści się bez nakładania. Wymagania: US1.4, NFR-21 */
    @Test
    fun showsWordOnlyWhenItFits() {
        val words = style.layerById(RAMP_WORDS_LAYER)
        assertEquals(MapaPochylnia.slowoOdPowiekszenia, words.getValue("minzoom").jsonPrimitive.double, "od tokenu")
        val layout = words.obj("layout")
        assertEquals(RAMP_WORD_IMAGE, layout.text("icon-image"), "obraz słowa")
        assertNull(layout["icon-allow-overlap"], "słowo nie nachodzi na inne symbole")
        assertEquals("left", layout.text("icon-anchor"), "słowo po prawej od znaku")
        assertEquals(BESIDE_SIGN.second, layout[BESIDE_SIGN.first], "słowo bez marginesu kolizji obok znaku")
    }

    /** Pochylnia nie jest celem dotyku: żaden znak dotyku nie czyta jej warstw. Wymagania: US1.4 */
    @Test
    fun leavesRampsOutOfTouch() {
        assertTrue(TouchSign.entries.none { it.layer in listOf(RAMP_SIGNS_LAYER, RAMP_WORDS_LAYER) }, "warstwy dotyku")
    }

    /** Pochylnia trafia do źródła [RAMPS_SOURCE] jako punkt z identyfikatorem. Wymagania: US1.4 */
    @Test
    fun putsRampsIntoSource() {
        val source = Json.parseToJsonElement(data.sourceTexts().getValue(RAMPS_SOURCE)).jsonObject
        val features = source.getValue("features").jsonArray
        val feature = features.single().jsonObject
        assertEquals("Point", feature.obj("geometry").text("type"), "punkt")
        assertEquals(RAMP.id, feature.obj("properties").text("id"), "identyfikator pochylni")
    }

    private fun JsonObject.obj(key: String): JsonObject = getValue(key).jsonObject

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    private companion object {
        const val SIZE_HEAD = 3
        val STOPS = listOf(16.25 to 22.0, 17.5 to 30.0)
        val RAMP = Ramp(id = "r-1", location = GeoPoint(longitude = 0.1, latitude = 0.1))
    }
}
