/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.area.AreaChoice
import io.github.dostepnykampus.feature.map.area.AreaList
import io.github.dostepnykampus.feature.map.area.AreaPanel
import io.github.dostepnykampus.feature.map.building.BuildingChoiceSheet
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Wspólny nagłówek arkuszy i paneli mapy: fokus początkowy na tytule oraz przycisk „Zamknij” nad tytułem przy
 * czcionce 200 %.
 *
 * Wymagania: NFR-17, NFR-18, NFR-20, NFR-53
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp")
class MapSheetHeaderTest {
    @get:Rule
    val compose = createComposeRule()

    /** Arkusz wyboru budynku stawia fokus na tytule po otwarciu. */
    @Test
    fun focusesBuildingChoiceTitle() {
        show { BuildingChoiceSheet(onClose = {}) {} }
        compose.onNodeWithText("Który budynek?").assertIsFocused()
    }

    /** Panel legendy i źródeł stawia fokus na tytule po otwarciu. */
    @Test
    fun focusesLegendTitle() {
        show { LegendContent(dataDay = null, hasPlan = false, onClose = {}) }
        compose.onNodeWithText("Legenda").assertIsFocused()
    }

    /** Panel wyboru terenu stawia fokus na tytule i przenosi „Zamknij” nad tytuł przy 200 %. */
    @Test
    fun movesCloseAboveTitleAt200() {
        val areas = AreaList(listOf(AreaChoice(name = "Kampus główny", buildings = 9, kilometers = null)))
        show(fontScale = 2f) { AreaPanel(areas = areas, onClose = {}, onChoose = {}) }
        val title = compose.onNodeWithText("Teren na mapie")
        title.assertIsFocused()
        val closeBounds = compose.onNodeWithText("Zamknij").getUnclippedBoundsInRoot()
        val titleBounds = title.getUnclippedBoundsInRoot()
        assertTrue(
            "Przy 200 % „Zamknij” stoi nad tytułem: close=$closeBounds, title=$titleBounds",
            closeBounds.bottom <= titleBounds.top,
        )
    }

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                DostepnyKampusTheme(content = content)
            }
        }
    }
}
