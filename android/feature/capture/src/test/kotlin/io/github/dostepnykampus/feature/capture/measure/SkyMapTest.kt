/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.location.GnssSystem
import io.github.dostepnykampus.core.location.Satellite
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Mapa nieba C1: położenie satelitów i systemy rozróżnione kształtem i podpisem. Wymagania: US6.5, NFR-21 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class SkyMapTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(vararg satellites: Satellite) {
        compose.setContent { DostepnyKampusTheme { SkyMap(Sky(satellites.toList())) } }
    }

    /**
     * Wiersz: GPS, Galileo i GLONASS da się odróżnić w odcieniach szarości.
     * Scenariusz: pomiar-precyzyjny.feature: Mapa nieba rozróżnia systemy GNSS nie tylko kolorem
     *
     * Wymagania: US6.5
     */
    @Test
    fun differsSystemsByShape() {
        val marks = listOf(GnssSystem.GPS, GnssSystem.GALILEO, GnssSystem.GLONASS, GnssSystem.BEIDOU).map { it.mark() }
        assertEquals("GPS, Galileo, GLONASS i BeiDou mają różne kształty", marks.size, marks.toSet().size)
    }

    @Test
    fun namesShapesInLegend() {
        show(satellite(GnssSystem.GPS), satellite(GnssSystem.GALILEO), satellite(GnssSystem.QZSS))
        compose.onNodeWithText("Mapa nieba").assertIsDisplayed().assert(isHeading())
        compose.onNodeWithText("GPS").assertIsDisplayed()
        compose.onNodeWithText("Galileo").assertIsDisplayed()
        compose.onNodeWithText("QZSS").assertIsDisplayed()
    }

    /** Wszystkie widoczne satelity, także nieużyte do pozycji, tekstem dla czytnika ekranu. Wymagania: NFR-18 */
    @Test
    fun describesSkyForScreenReader() {
        show(satellite(GnssSystem.GPS), satellite(GnssSystem.GPS, isUsed = false), satellite(GnssSystem.GLONASS))
        compose.onNodeWithContentDescription("Mapa nieba, widoczne satelity: GPS 2, GLONASS 1").assertIsDisplayed()
    }

    /**
     * Mapa nieba w niskim oknie ma najwyżej 60% wysokości okna, w zwykłym oknie pionowym 240 dp.
     * Wymagania: NFR-22, NFR-53
     */
    @Test
    @Config(qualifiers = "w800dp-h360dp")
    fun limitsMapHeightInShortWindow() {
        assertEquals("Mapa nieba w oknie 360 dp ma 216 dp (60%)", 216f, mapHeight().value, DELTA)
    }

    @Test
    fun keepsMapHeightInTallWindow() {
        assertEquals("Mapa nieba w oknie pionowym ma 240 dp", 240.dp.value, mapHeight().value, DELTA)
    }

    @Test
    fun drawsEmptySky() {
        show()
        compose.onNodeWithContentDescription("Mapa nieba: nie widać jeszcze satelitów").assertIsDisplayed()
    }

    /**
     * Położenie satelity na mapie z azymutu i wysokości: zenit w środku, horyzont na brzegu, północ u góry.
     * Scenariusz: pomiar-precyzyjny.feature: Mapa nieba rozróżnia systemy GNSS nie tylko kolorem
     *
     * Wymagania: US6.5
     */
    @Test
    fun putsZenithCenterNorthUp() {
        assertEquals(0f, skyOffset(azimuthDegrees = 0.0, elevationDegrees = 90.0, radius = 100f).getDistance(), DELTA)
        assertEquals(-100f, skyOffset(azimuthDegrees = 0.0, elevationDegrees = 0.0, radius = 100f).y, DELTA)
        assertEquals(50f, skyOffset(azimuthDegrees = 90.0, elevationDegrees = 45.0, radius = 100f).x, DELTA)
    }

    private fun mapHeight(): Dp {
        show(satellite(GnssSystem.GPS))
        return compose.onNodeWithContentDescription("Mapa nieba, widoczne satelity: GPS 1").getBoundsInRoot().height
    }

    private fun satellite(system: GnssSystem, isUsed: Boolean = true): Satellite =
        Satellite(system = system, id = 1, azimuthDegrees = 45.0, elevationDegrees = 30.0, isUsedInFix = isUsed)

    private companion object {
        const val DELTA = 1e-3f
    }
}
