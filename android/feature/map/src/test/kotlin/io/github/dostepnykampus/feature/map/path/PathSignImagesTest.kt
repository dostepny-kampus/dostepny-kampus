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
import io.github.dostepnykampus.core.map.style.RAMP_REMARK_SIGN_IMAGE
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_DP
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_IMAGE
import io.github.dostepnykampus.core.map.style.RAMP_WORD_IMAGE
import io.github.dostepnykampus.core.map.style.REMARK_SIGN_IMAGE
import io.github.dostepnykampus.feature.map.style.MapImages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.ceil

/**
 * Obrazy znaków na ścieżkach mapy V1: znak i słowo „Pochylnia” oraz znak „Uwaga na ścieżce”.
 *
 * Wymagania: US1.4, NFR-21
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PathSignImagesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * Wiersz: V1, pochylnia i uwaga na ścieżce jako znaki o największym boku znaku pochylni z tokenów, słowo obok
     * pochylni.
     *
     * Wymagania: US1.4, NFR-21
     */
    @Test
    fun drawsSignsAndWord() {
        val images = pathSignImages(images(word = "Pochylnia"))

        assertEquals("obrazy znaków i słowa", SIGNS + RAMP_WORD_IMAGE, images.keys)
        val sides = SIGNS.map { images.getValue(it).width }
        assertEquals("bok znaków w pikselach", List(3) { ceil(RAMP_SIGN_DP * DENSITY).toInt() }, sides)
        assertTrue("słowo ma treść", images.getValue(RAMP_WORD_IMAGE).width > 0)
    }

    /** Bez słowa zostają same znaki. Wymagania: US1.4 */
    @Test
    fun drawsSignsWithoutWord() {
        val images = pathSignImages(images(word = null))

        assertEquals("bez słowa same znaki", SIGNS, images.keys)
    }

    private fun images(word: String?): MapImages {
        var colors: MapColors? = null
        compose.setContent { DostepnyKampusTheme { colors = DostepnyKampusTheme.mapColors } }
        compose.waitForIdle()
        return MapImages(colors = checkNotNull(colors), density = DENSITY, labelSize = LABEL_PX, rampWord = word)
    }

    private companion object {
        val SIGNS = setOf(RAMP_SIGN_IMAGE, REMARK_SIGN_IMAGE, RAMP_REMARK_SIGN_IMAGE)
        const val DENSITY = 2f
        const val LABEL_PX = 28f
    }
}
