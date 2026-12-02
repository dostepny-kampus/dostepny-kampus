/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val CLOSE = "Zamknij"
private const val ROWS = 80
private const val SHORT_SWIPE = 60f

/**
 * Niskie okno (telefon w poziomie): nagłówek arkusza „Który budynek?” z „Zamknij” chowa się przy przewijaniu treści
 * w dół i wraca przy przewijaniu w górę, jak nagłówki innych arkuszy nad mapą.
 *
 * Wymagania: NFR-52, NFR-20, NFR-22
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp")
class ChoiceSheetHeaderTest {
    @get:Rule
    val compose = createComposeRule()

    /**
     * Wiersz: przewinięcie w dół chowa nagłówek, a krótkie przewinięcie w górę przywraca go od razu, choć treść
     * nie wróciła na początek.
     *
     * Wymagania: NFR-52
     */
    @Test
    fun hidesHeaderOnScroll() {
        compose.setContent {
            DostepnyKampusTheme {
                BuildingChoiceSheet(onClose = {}, modifier = Modifier.fillMaxHeight()) {
                    repeat(ROWS) { Text("Budynek $it", Modifier.fillMaxWidth()) }
                }
            }
        }

        repeat(4) { compose.onRoot().performTouchInput { swipeUp() } }
        compose.waitForIdle()
        assertTrue("nagłówek schowany: ${close()}", close().bottom <= 1.dp)
        compose.onRoot().performTouchInput { swipeDown(startY = centerY, endY = centerY + SHORT_SWIPE) }
        compose.waitForIdle()
        assertTrue("nagłówek wrócił: ${close()}", close().top >= 0.dp)
        compose.onNodeWithText("Budynek 0").assertIsNotDisplayed()
    }

    private fun close(): DpRect = compose.onNodeWithText(CLOSE).getUnclippedBoundsInRoot()
}
