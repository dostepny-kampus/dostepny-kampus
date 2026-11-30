/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.MapColors
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_DP
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_IMAGE
import io.github.dostepnykampus.core.map.style.RAMP_WORD_IMAGE
import io.github.dostepnykampus.feature.map.style.MapImages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.ceil

/** Obrazy pochylni dla mapy V1: znak i słowo „Pochylnia”. Wymagania: US1.4, NFR-21 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RampImagesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Wiersz: V1, pochylnia jako znak o największym boku z tokenów i słowo obok. Wymagania: US1.4, NFR-21 */
    @Test
    fun drawsSignAndWord() {
        val images = rampImages(images(word = "Pochylnia"))

        assertEquals("obrazy znaku i słowa", setOf(RAMP_SIGN_IMAGE, RAMP_WORD_IMAGE), images.keys)
        val sign = images.getValue(RAMP_SIGN_IMAGE)
        assertEquals("bok znaku w pikselach", ceil(RAMP_SIGN_DP * DENSITY).toInt(), sign.width)
        assertTrue("słowo ma treść", images.getValue(RAMP_WORD_IMAGE).width > 0)
    }

    /** Bez słowa pochylnia ma sam znak. Wymagania: US1.4 */
    @Test
    fun drawsSignWithoutWord() {
        val images = rampImages(images(word = null))

        assertEquals("bez słowa sam znak", setOf(RAMP_SIGN_IMAGE), images.keys)
    }

    private fun images(word: String?): MapImages {
        var colors: MapColors? = null
        compose.setContent { DostepnyKampusTheme { colors = DostepnyKampusTheme.mapColors } }
        compose.waitForIdle()
        return MapImages(colors = checkNotNull(colors), density = DENSITY, labelSize = LABEL_PX, rampWord = word)
    }

    private companion object {
        const val DENSITY = 2f
        const val LABEL_PX = 28f
    }
}
