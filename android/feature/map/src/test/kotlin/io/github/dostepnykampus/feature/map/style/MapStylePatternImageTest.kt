/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.MapColors
import io.github.dostepnykampus.core.model.room.RoomCategory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Obrazy wzoru planu w barwach tokenów: kreski na klatce i kropki na toalecie. Wymagania: US16.1, NFR-21 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MapStylePatternImageTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun drawsPatternInTokenColors() {
        var palette: MapColors? = null
        compose.setContent { DostepnyKampusTheme { palette = DostepnyKampusTheme.mapColors } }
        compose.waitForIdle()
        val colors = checkNotNull(palette)
        val images = planPatternImages(MapImages(colors = colors, density = 2f, labelSize = 40f))
        val stairs = pixelsOf(images.getValue(planPatternImage(RoomCategory.STAIRCASE)))
        val toilet = pixelsOf(images.getValue(planPatternImage(RoomCategory.ACCESSIBLE_TOILET)))

        assertEquals(
            "Kreski klatki nie mają barw wzoru i tła z tokenów",
            listOf(true, true),
            listOf(colors.pWzor.toArgb(), colors.pInne.toArgb()).map { it in stairs },
        )
        assertEquals(
            "Kropki toalety nie mają barw wzoru i tła z tokenów",
            listOf(true, true),
            listOf(colors.pWzor.toArgb(), colors.pWc.toArgb()).map { it in toilet },
        )
    }

    private fun pixelsOf(image: Bitmap): IntArray {
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        return pixels
    }
}
