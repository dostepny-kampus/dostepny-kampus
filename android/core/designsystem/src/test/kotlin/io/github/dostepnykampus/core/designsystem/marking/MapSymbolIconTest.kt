/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.marking

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.room.RoomCategory
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TAG = "znak"

/** Znak z mapy w treści ekranu: stały rozmiar i ten sam kontur `tusz` co na mapie. Wymagania: NFR-21, US16.1 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class MapSymbolIconTest {
    @get:Rule
    val compose = createComposeRule()

    /** Znak windy w rozmiarze 18 dp ma ten bok i rysuje kontur w kolorze `tusz`. */
    @Test
    fun drawsPlanSignAtSize() {
        var ink = 0
        compose.setContent {
            DostepnyKampusTheme {
                ink = DostepnyKampusTheme.mapColors.tusz.toArgb()
                MapSymbolIcon(
                    symbol = MapSymbol.Plan(RoomCategory.ELEVATOR),
                    modifier = Modifier.testTag(TAG),
                    size = 18.dp,
                )
            }
        }
        val node = compose.onNodeWithTag(TAG).assertWidthIsEqualTo(18.dp).assertHeightIsEqualTo(18.dp)
        val image = node.captureToImage().asAndroidBitmap()
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        assertTrue("znak windy ma kontur i wypełnienie `tusz`", pixels.any { it == ink })
    }
}
