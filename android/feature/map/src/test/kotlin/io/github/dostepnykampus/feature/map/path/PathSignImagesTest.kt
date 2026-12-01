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
import io.github.dostepnykampus.core.map.style.REMARK_SIGN_IMAGE
import io.github.dostepnykampus.feature.map.style.MapImages
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.ceil

/**
 * Obrazy znaków na ścieżkach mapy V1: znak pochylni i znak „Uwaga na ścieżce”.
 *
 * Wymagania: US1.4, NFR-21
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PathSignImagesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * Wiersz: V1, pochylnia i uwaga na ścieżce jako znaki o największym boku znaku pochylni z tokenów, bez słowa
     * „Pochylnia”.
     *
     * Wymagania: US1.4, NFR-21
     */
    @Test
    fun drawsSignsWithoutWord() {
        val images = pathSignImages(images())

        assertEquals("same znaki, bez słowa", setOf(RAMP_SIGN_IMAGE, REMARK_SIGN_IMAGE), images.keys)
        val sides = listOf(RAMP_SIGN_IMAGE, REMARK_SIGN_IMAGE).map { images.getValue(it).width }
        assertEquals("bok znaków w pikselach", List(2) { ceil(RAMP_SIGN_DP * DENSITY).toInt() }, sides)
    }

    private fun images(): MapImages {
        var colors: MapColors? = null
        compose.setContent { DostepnyKampusTheme { colors = DostepnyKampusTheme.mapColors } }
        compose.waitForIdle()
        return MapImages(colors = checkNotNull(colors), density = DENSITY, labelSize = LABEL_PX)
    }

    private companion object {
        const val DENSITY = 2f
        const val LABEL_PX = 28f
    }
}
