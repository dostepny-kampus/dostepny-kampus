/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.MapColors

/** Gęstość ekranu obrazów mapy w testach: 2 piksele na dp. */
internal const val TEST_IMAGE_DENSITY = 2f

/** Wysokość podpisu obrazów mapy w testach w pikselach. */
internal const val TEST_LABEL_PX = 28f

/**
 * Wygląd obrazów mapy w barwach mapy z motywu aplikacji, gęstości [density] i wysokości podpisu [labelSize]
 * w pikselach; barwy daje treść ustawiona w tej regule.
 */
internal fun ComposeContentTestRule.mapImages(
    density: Float = TEST_IMAGE_DENSITY,
    labelSize: Float = TEST_LABEL_PX,
): MapImages {
    var colors: MapColors? = null
    setContent { DostepnyKampusTheme { colors = DostepnyKampusTheme.mapColors } }
    waitForIdle()
    return MapImages(colors = checkNotNull(colors), density = density, labelSize = labelSize)
}
