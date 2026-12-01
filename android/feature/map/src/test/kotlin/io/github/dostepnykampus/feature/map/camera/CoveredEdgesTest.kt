/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.random.Random

private const val PX_PER_DP = 2.625f

private const val SAME_DEGREES = 1e-9

private const val CASES = 200

/**
 * Geometria części mapy odkrytej spod paska, karty od dołu i arkusza z boku na prostokątach testowych (nie dane
 * PWr): kamera bez dopełnienia pokazuje punkt na środku części odkrytej tak, jak MapLibre z dopełnieniem.
 */
class CoveredEdgesTest {
    private val random = Random(seed = 4825)

    /** Wiersz: bez zasłonięcia punkt na środku części odkrytej to środek kamery. Wymagania: NFR-56 */
    @Test
    fun showsFocusInCentreWithoutCover() {
        val focus = view(longitude = 17.06, latitude = 51.107, zoom = 17.0)

        assertSame(expected = focus, actual = CoveredEdges().cameraShowing(focus))
    }

    /**
     * Wiersz: karta od dołu, pasek i arkusz z boku: kamera bez dopełnienia ma ten sam obraz co kamera MapLibre
     * z celem w punkcie i dopełnieniem z tych krawędzi. Wymagania: US2.8, NFR-51, NFR-56
     */
    @Test
    fun matchesCameraWithPadding() {
        repeat(CASES) {
            val inset = MapInset(top = randomPx(), bottom = randomPx(), end = randomPx())
            val focus = randomView()

            val padded = focus.under(from = inset, to = MapInset(), pxPerDp = PX_PER_DP)

            assertSame(expected = padded, actual = inset.edges(PX_PER_DP).cameraShowing(focus))
        }
    }

    /** Wiersz: punkt odczytany z kamery to punkt, który kamera pokazuje. Wymagania: NFR-56 */
    @Test
    fun readsFocusBack() {
        repeat(CASES) {
            val edges = CoveredEdges(topDp = randomDp(), bottomDp = randomDp(), endDp = randomDp())
            val focus = randomView()

            assertSame(expected = focus, actual = edges.focusOf(edges.cameraShowing(focus)))
        }
    }

    /**
     * Wiersz: karta 280 dp od dołu: środek części odkrytej leży 140 dp na północ od środka całego widoku.
     * Wymagania: US2.8
     */
    @Test
    fun liftsFocusAboveCard() {
        val focus = view(longitude = 17.06, latitude = 51.107, zoom = 17.0)

        val camera = CoveredEdges(bottomDp = 280.0).cameraShowing(focus)

        assertSame(expected = focus.shiftedNorth(-140.0), actual = camera)
    }

    /**
     * Wiersz: karta 280 dp od dołu: granica kamer gestu leży 140 dp na południe od granicy punktów nad kartą, więc
     * budynek przy południowym brzegu terenu da się wyciągnąć nad kartę. Wymagania: US2.8, BR-G5
     */
    @Test
    fun shiftsBoundsBelowCard() {
        val focus = CampusBounds(west = 17.05, south = 51.10, east = 17.07, north = 51.11)

        val bounds = CoveredEdges(bottomDp = 280.0).cameraBounds(focus = focus, zoom = 17.0)

        val south = view(longitude = 17.05, latitude = 51.10, zoom = 17.0).shiftedNorth(-140.0).center
        assertEquals(south.latitude, bounds.south, SAME_DEGREES, "południe")
        assertEquals(focus.west, bounds.west, SAME_DEGREES, "zachód")
    }

    private fun assertSame(expected: MapCamera, actual: MapCamera) {
        assertEquals(expected.center.longitude, actual.center.longitude, SAME_DEGREES, "długość $actual")
        assertEquals(expected.center.latitude, actual.center.latitude, SAME_DEGREES, "szerokość $actual")
        assertEquals(expected.zoom, actual.zoom, SAME_DEGREES, "powiększenie $actual")
    }

    private fun randomPx(): Double = random.nextDouble(from = 0.0, until = 1200.0)

    private fun randomDp(): Double = random.nextDouble(from = 0.0, until = 500.0)

    private fun randomView(): MapCamera =
        view(
            longitude = random.nextDouble(from = 16.9, until = 17.2),
            latitude = random.nextDouble(from = 51.0, until = 51.2),
            zoom = random.nextDouble(from = 14.0, until = 20.0),
        )

    private fun view(longitude: Double, latitude: Double, zoom: Double) =
        MapCamera(center = GeoPoint(longitude = longitude, latitude = latitude), zoom = zoom)
}
