/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.area

import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.feature.map.camera.CameraEvents
import io.github.dostepnykampus.feature.map.camera.CameraMotion
import io.github.dostepnykampus.feature.map.style.MapStyleTarget
import io.github.dostepnykampus.feature.map.style.hideBasemap
import io.github.dostepnykampus.feature.map.style.revealBasemap
import io.github.dostepnykampus.feature.map.style.showBasemap

/**
 * Jedyny właściciel terenu i podkładu w stylu mapy. Teren w stylu ([shown]) zmienia się przy zmianie terenu
 * i przez zdarzenia sterownika kamery, nie przez port kamery. Podkład nowego stylu albo terenu czeka ukryty na
 * kafelki, a kafelki podkładu wolno pobierać tylko w prostokątach podanych do [onTileAreas].
 *
 * Wymagania: US1.8, NFR-39, NFR-56
 */
internal class MapStyleOwner(first: StyleArea, private val onTileAreas: (List<CampusBounds>) -> Unit = {}) :
    CameraEvents {
    private val flight = FlightArea(first)
    private val reveal = BasemapReveal()

    /** Teren pokazany w stylu; zmiana rekomponuje widok mapy. */
    val shown: StyleArea get() = flight.shown

    init {
        onTileAreas(flight.tileAreas)
    }

    /** Nowy teren [next] przy powiększeniu [zoom]. */
    fun area(next: StyleArea, zoom: Double) {
        flight.zoom(zoom)
        flight.area(next)
        onTileAreas(flight.tileAreas)
    }

    override fun started(motion: CameraMotion, zoom: Double) {
        flight.zoom(zoom)
        flight.start(motion)
        onTileAreas(flight.tileAreas)
    }

    override fun rested(zoom: Double) {
        flight.zoom(zoom)
        flight.endFlight()
        onTileAreas(flight.tileAreas)
    }

    /** Nowo wczytany styl [target]: podkład ukryty do wczytania kafelków. */
    fun loaded(target: MapStyleTarget) = hide(target)

    /** Teren [area] w wczytanym stylu [target]; podkład ukryty do wczytania kafelków, chyba że zostaje na ekranie. */
    fun show(target: MapStyleTarget, area: StyleArea) {
        target.showBasemap(basemap = area.basemap)
        if (!flight.isBasemapKept) hide(target)
    }

    /**
     * Klatka mapy przy powiększeniu [zoom], [isFull] z wczytanymi kafelkami w widoku: ukryty podkład zaczyna
     * przenikać w [target] przez [fadeMillis] ms raz, w pierwszej takiej klatce. Bez stylu ([target] `null`)
     * ta klatka przepada.
     */
    fun frame(target: MapStyleTarget?, isFull: Boolean, zoom: Double, fadeMillis: Long) {
        val isDue = reveal.frame(isFull = isFull, zoom = zoom, minZoom = shown.hiddenBelow)
        if (isDue && target != null) target.revealBasemap(millis = fadeMillis)
    }

    private fun hide(target: MapStyleTarget) {
        target.hideBasemap()
        reveal.hide()
    }
}
