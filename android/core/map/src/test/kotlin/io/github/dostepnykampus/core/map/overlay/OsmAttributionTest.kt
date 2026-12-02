/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Podpis OpenStreetMap na mapie, wspólny dla map V1 i R1. Wymagania: NFR-37 */
@RunWith(RobolectricTestRunner::class)
class OsmAttributionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Dotknięcie podpisu otwiera stronę praw autorskich OpenStreetMap. Wymagania: NFR-37 */
    @Test
    fun opensCopyright() {
        val opened = mutableListOf<String>()
        val handler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }
        compose.setContent { CompositionLocalProvider(LocalUriHandler provides handler) { OsmAttribution() } }

        compose.onNodeWithText("© OpenStreetMap").performClick()

        assertEquals("otwarta strona", listOf(OSM_COPYRIGHT), opened)
    }
}
