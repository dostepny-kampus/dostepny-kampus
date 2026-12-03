/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.shiftedEast
import io.github.dostepnykampus.core.map.camera.shiftedNorth
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint

/**
 * Krawędzie mapy zasłonięte w dp: [topDp] paskiem, [bottomDp] kartą albo arkuszem od dołu, [endDp] arkuszem
 * z boku. Środek części odkrytej leży o połowę różnicy góry i dołu niżej i o połowę [endDp] na lewo od środka
 * całego widoku. To jedyne miejsce, które przelicza punkt na środku części odkrytej na kamerę bez dopełnienia.
 *
 * Wymagania: US2.8, NFR-51, NFR-56
 */
internal class CoveredEdges(val topDp: Double = 0.0, val bottomDp: Double = 0.0, val endDp: Double = 0.0) {
    /** Kamera bez dopełnienia, która pokazuje punkt [focus] na środku części odkrytej, z powiększeniem [focus]. */
    fun cameraShowing(focus: MapCamera): MapCamera = focus.shiftedNorth((topDp - bottomDp) / 2).shiftedEast(endDp / 2)

    /** Punkt na środku części odkrytej przy kamerze bez dopełnienia [camera]; odwrotność [cameraShowing]. */
    fun focusOf(camera: MapCamera): MapCamera = camera.shiftedEast(-endDp / 2).shiftedNorth(-(topDp - bottomDp) / 2)

    /**
     * O ile dp na północ idzie punkt na środku części odkrytej, gdy te krawędzie zastąpią [before] przy tej samej
     * kamerze.
     */
    fun focusNorthOf(before: CoveredEdges): Double = (before.topDp - before.bottomDp - topDp + bottomDp) / 2

    /**
     * O ile dp na zachód idzie punkt na środku części odkrytej, gdy te krawędzie zastąpią [before] przy tej samej
     * kamerze.
     */
    fun focusWestOf(before: CoveredEdges): Double = (endDp - before.endDp) / 2

    /** Prostokąt kamer bez dopełnienia przy powiększeniu [zoom], które pokazują punkty prostokąta [focus]. */
    fun cameraBounds(focus: CampusBounds, zoom: Double): CampusBounds {
        val southWest = cameraShowing(MapCamera(GeoPoint(longitude = focus.west, latitude = focus.south), zoom)).center
        val northEast = cameraShowing(MapCamera(GeoPoint(longitude = focus.east, latitude = focus.north), zoom)).center
        return CampusBounds(
            west = southWest.longitude,
            south = southWest.latitude,
            east = northEast.longitude,
            north = northEast.latitude,
        )
    }
}

/** Te same krawędzie w dp przy [pxPerDp] pikselach na dp. */
internal fun MapInset.edges(pxPerDp: Float): CoveredEdges =
    CoveredEdges(topDp = top / pxPerDp, bottomDp = bottom / pxPerDp, endDp = end / pxPerDp)

/**
 * Ten sam obraz mapy dla punktu na środku części odkrytej spod krawędzi [from] po zmianie krawędzi na [to]
 * (piksele, [pxPerDp] pikseli na dp): punkt na środku części odkrytej spod [to]; te same krawędzie zostawiają
 * punkt bez przeliczenia.
 *
 * Wymagania: US2.8, US18.1, NFR-51, NFR-56
 */
internal fun MapCamera.reframed(from: MapInset, to: MapInset, pxPerDp: Float): MapCamera =
    if (from == to) this else to.edges(pxPerDp).focusOf(from.edges(pxPerDp).cameraShowing(this))
