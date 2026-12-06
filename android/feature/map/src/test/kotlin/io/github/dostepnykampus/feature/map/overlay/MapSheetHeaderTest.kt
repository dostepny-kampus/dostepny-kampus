/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.area.AreaChoice
import io.github.dostepnykampus.feature.map.area.AreaList
import io.github.dostepnykampus.feature.map.area.AreaPanel
import io.github.dostepnykampus.feature.map.building.BuildingChoiceSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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

    private var inputMode: InputModeManager? = null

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

    /** Tytuł z fokusem nadanym z kodu w trybie dotyku nie ma ramki. */
    @Test
    fun drawsNoRingInTouchMode() {
        show { BuildingChoiceSheet(onClose = {}) {} }
        val title = compose.onNodeWithText("Który budynek?")
        title.assertIsFocused()
        assertEquals("bez ramki w trybie dotyku", 1, titleBand().distinct().size)
    }

    /** Tytuł z fokusem w trybie klawiatury ma ramkę. */
    @Test
    fun drawsRingOnTitleInKeyboardMode() {
        show { BuildingChoiceSheet(onClose = {}) {} }
        compose.runOnIdle { inputMode?.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithText("Który budynek?").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.waitForIdle()
        assertNotEquals("ramka nad tytułem", 1, titleBand().distinct().size)
    }

    private fun titleBand(): List<Int> {
        val bounds = compose.onNodeWithText("Który budynek?").getUnclippedBoundsInRoot()
        val top = bounds.top.value.toInt()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        return (1..RING_BAND).map { image.getPixel(image.width / 2, top - it) }
    }

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) {
        compose.setContent {
            inputMode = LocalInputModeManager.current
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                DostepnyKampusTheme(content = content)
            }
        }
    }

    private companion object {
        const val RING_BAND = 5
    }
}
