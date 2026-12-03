/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Podpis mapy z OpenMapTiles i OpenStreetMap, wspólny dla map V1, C1 i R1. Wymagania: NFR-37, NFR-53 */
@RunWith(RobolectricTestRunner::class)
class MapAttributionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()

    /** Każda nazwa jest osobnym odnośnikiem do strony licencji swojego źródła. Wymagania: NFR-37 */
    @Test
    fun opensEachSource() {
        show(width = WIDE)

        compose.onNodeWithText(OPENMAPTILES).performClick()
        compose.onNodeWithText(OSM).performClick()

        assertEquals("otwarte strony", listOf(OPENMAPTILES_SITE, OSM_COPYRIGHT), opened)
    }

    /** TalkBack czyta dwa odnośniki, każdy z obszarem dotyku co najmniej 48 dp. Wymagania: NFR-37, NFR-53 */
    @Test
    fun givesEachLinkTouchTarget() {
        show(width = WIDE)

        listOf(OPENMAPTILES, OSM).forEach { name ->
            val node = compose.onNodeWithText(name).fetchSemanticsNode()
            assertEquals("rola $name", Role.Button, node.config[SemanticsProperties.Role])
            val bounds = compose.onNodeWithText(name).getUnclippedBoundsInRoot()
            val height = bounds.bottom - bounds.top
            assertTrue("wysokość celu $name: $height", height >= CeleDotyku.minimum)
        }
    }

    /** Gdy oba odnośniki się mieszczą, stoją w jednym wierszu z kropką między nimi. Wymagania: NFR-37 */
    @Test
    fun keepsOneLineWhenFits() {
        show(width = WIDE)

        val first = compose.onNodeWithText(OPENMAPTILES).getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText(OSM).getUnclippedBoundsInRoot()
        assertEquals("jeden wiersz", first.top, second.top)
        assertTrue("OpenStreetMap na prawo", second.left >= first.right)
        compose.onNodeWithText(DOT, useUnmergedTree = true).assertIsDisplayed()
    }

    /** W wąskim miejscu podpis łamie się na dwa wiersze, bez kropki. Wymagania: NFR-37 */
    @Test
    fun wrapsWhenNarrow() {
        show(width = NARROW)

        val first = compose.onNodeWithText(OPENMAPTILES).getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText(OSM).getUnclippedBoundsInRoot()
        assertTrue("OpenStreetMap pod OpenMapTiles", second.top > first.top)
        assertEquals("ten sam lewy brzeg", first.left, second.left)
        compose.onNodeWithText(DOT, useUnmergedTree = true).assertIsNotDisplayed()
    }

    private fun show(width: Dp) {
        val handler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                Box(Modifier.width(width)) { MapAttribution() }
            }
        }
    }

    private companion object {
        const val OPENMAPTILES = "© OpenMapTiles"
        const val OSM = "© OpenStreetMap"
        const val DOT = "·"
        val WIDE = 360.dp
        val NARROW = 60.dp
    }
}
