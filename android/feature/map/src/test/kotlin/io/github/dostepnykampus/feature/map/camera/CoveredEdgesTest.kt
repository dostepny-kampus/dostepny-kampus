/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import io.github.dostepnykampus.core.map.camera.CoveredEdges
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.MapInset
import io.github.dostepnykampus.core.map.camera.edges
import io.github.dostepnykampus.core.map.camera.shiftedEast
import io.github.dostepnykampus.core.map.camera.shiftedNorth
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
     * Wiersz: arkusz z boku 360 dp przy prawej krawędzi: kamera leży 180 dp na wschód od punktu na środku części
     * obok arkusza. Wymagania: NFR-51
     */
    @Test
    fun shiftsCameraBesideSheet() {
        val focus = view(longitude = 17.06, latitude = 51.107, zoom = 17.0)

        val camera = MapInset(end = 360.0 * PX_PER_DP).edges(PX_PER_DP).cameraShowing(focus)

        assertSame(expected = focus.shiftedEast(180.0), actual = camera)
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

    /**
     * Wiersz: dotknięcie konturu pod paskiem 56 dp otwiera kartę 280 dp: przy tej samej kamerze środek części
     * odkrytej idzie 168 dp na północ. Wymagania: US2.8
     */
    @Test
    fun movesFocusForCardOverBar() {
        val bar = CoveredEdges(topDp = 56.0)
        val card = CoveredEdges(bottomDp = 280.0)

        assertEquals(168.0, card.focusNorthOf(bar), SAME_DEGREES, "przesunięcie na północ")
        val camera = bar.cameraShowing(view(longitude = 17.06, latitude = 51.107, zoom = 17.0))
        assertSame(expected = bar.focusOf(camera).shiftedNorth(168.0), actual = card.focusOf(camera))
    }

    private fun assertSame(expected: MapCamera, actual: MapCamera) {
        assertEquals(expected.center.longitude, actual.center.longitude, SAME_DEGREES, "długość $actual")
        assertEquals(expected.center.latitude, actual.center.latitude, SAME_DEGREES, "szerokość $actual")
        assertEquals(expected.zoom, actual.zoom, SAME_DEGREES, "powiększenie $actual")
    }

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
