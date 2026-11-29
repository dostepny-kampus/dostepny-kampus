/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.area

import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.feature.map.camera.CameraMotion
import io.github.dostepnykampus.feature.map.campus.MapSelection
import io.github.dostepnykampus.feature.map.style.Basemap
import io.github.dostepnykampus.feature.map.style.RecordingStyleTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Właściciel stylu mapy: teren, kafelki i podkład ze zdarzeń sterownika kamery (prostokąty testowe, nie dane PWr). */
class MapStyleOwnerTest {
    private val main = areaOf(CampusBounds(west = 0.0, south = 0.0, east = 0.01, north = 0.01), minZoom = 14.5)
    private val other = areaOf(CampusBounds(west = 0.03, south = 0.0, east = 0.04, north = 0.01), minZoom = 15.0)
    private val tiles = mutableListOf<List<CampusBounds>>()
    private val owner = MapStyleOwner(first = main, onTileAreas = { tiles += it })
    private val style = RecordingStyleTarget()

    /**
     * Wiersz: V1, zmiana terenu w przelocie: teren w stylu zmienia się po spoczynku kamery zgłoszonym przez
     * sterownik, a kafelki podkładu w przelocie są z obu terenów, po nim z nowego.
     *
     * Wymagania: US1.8, NFR-39
     */
    @Test
    fun changesAreaThroughCameraEvents() {
        owner.started(motion = CameraMotion.FLIGHT, zoom = 16.0)
        owner.area(next = other, zoom = 16.0)
        assertEquals(main.area, owner.shown.area, "w przelocie stary teren")
        assertEquals(listOf(main.area.bounds, other.area.bounds), tiles.last(), "w przelocie kafelki obu terenów")
        owner.rested(zoom = 12.0)
        assertEquals(other, owner.shown, "po spoczynku nowy teren")
        assertEquals(listOf(other.area.bounds), tiles.last(), "po spoczynku kafelki nowego terenu")
    }

    /**
     * Wiersz: V1, zmiana terenu bez przelotu przy oddalonej mapie: podkład nowego terenu czeka ukryty i przenika
     * raz, w pierwszej pełnej klatce przy jego powiększeniu.
     *
     * Wymagania: US1.8, NFR-56
     */
    @Test
    fun revealsBasemapOnce() {
        owner.area(next = other, zoom = 10.0)
        owner.show(target = style, area = owner.shown)
        assertTrue(style.fades.isNotEmpty() && style.fades.all { it == 0f }, "podkład ukryty: ${style.fades}")
        owner.frame(target = style, isFull = false, zoom = 16.0, fadeMillis = FADE_MILLIS)
        owner.frame(target = style, isFull = true, zoom = 10.0, fadeMillis = FADE_MILLIS)
        assertTrue(style.fades.all { it == 0f }, "bez kafelków albo poniżej podkładu nadal ukryty")
        owner.frame(target = style, isFull = true, zoom = 16.0, fadeMillis = FADE_MILLIS)
        val shown = style.fades.size
        owner.frame(target = style, isFull = true, zoom = 16.0, fadeMillis = FADE_MILLIS)
        assertEquals(1f, style.fades.last(), "podkład przenika")
        assertEquals(shown, style.fades.size, "przenika raz")
    }

    /** Nowo wczytany styl ma podkład ukryty do pierwszej pełnej klatki. Wymagania: US1.8, NFR-56 */
    @Test
    fun hidesBasemapOfNewStyle() {
        owner.loaded(style)
        assertTrue(style.fades.isNotEmpty() && style.fades.all { it == 0f }, "podkład ukryty: ${style.fades}")
        owner.frame(target = style, isFull = true, zoom = 16.0, fadeMillis = FADE_MILLIS)
        assertEquals(1f, style.fades.last(), "podkład przenika")
    }

    private fun areaOf(bounds: CampusBounds, minZoom: Double): StyleArea =
        styleAreaOf(selection = MapSelection(bounds = bounds), basemap = Basemap(minZoom = minZoom))

    private companion object {
        const val FADE_MILLIS = 300L
    }
}
