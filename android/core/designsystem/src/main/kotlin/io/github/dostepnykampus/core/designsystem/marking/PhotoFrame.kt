/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.marking

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val PHOTO_ASPECT_RATIO = 4f / 3f
private const val PHOTO_WINDOW_SHARE = 0.4f
private val PhotoMaxHeight = 240.dp

/**
 * Wysokość ramki zdjęcia przy szerokości [maxWidth] w oknie o wysokości [windowHeight]: proporcje 4:3, najwyżej
 * 240 dp i najwyżej 40% wysokości okna.
 *
 * Wymagania: NFR-12
 */
internal fun frameHeightFor(maxWidth: Dp, windowHeight: Dp): Dp =
    (maxWidth / PHOTO_ASPECT_RATIO).coerceAtMost(PhotoMaxHeight).coerceAtMost(windowHeight * PHOTO_WINDOW_SHARE)

/**
 * Wysokość ramki zdjęcia przy szerokości [maxWidth] w bieżącym oknie.
 *
 * Wymagania: NFR-12
 */
@Composable
public fun photoFrameHeight(maxWidth: Dp): Dp {
    val containerSize = LocalWindowInfo.current.containerSize
    val windowHeight = with(LocalDensity.current) { containerSize.height.toDp() }
    return frameHeightFor(maxWidth = maxWidth, windowHeight = windowHeight)
}
