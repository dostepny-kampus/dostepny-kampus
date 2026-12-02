/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.status

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Stany wspólne ekranów ról pracowniczych: teksty z wymagań i czynność przycisku.
 *
 * Wymagania: NFR-50, US14.1
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class StaffProblemTest {
    @get:Rule
    val compose = createComposeRule()

    private var actions = 0

    @Test
    fun showsOffline() {
        show(StaffProblem.OFFLINE)
        compose.onNodeWithText("Bez internetu").assertIsDisplayed()
        compose.onNodeWithText(OFFLINE).assertIsDisplayed()
        compose.onNodeWithText("Spróbuj ponownie").performClick()
        assertEquals("ponowienie po braku sieci", 1, actions)
    }

    @Test
    fun showsServerError() {
        show(StaffProblem.SERVER)
        compose.onNodeWithText("Serwer chwilowo nie odpowiada. Spróbuj ponownie za kilka minut.").assertIsDisplayed()
        compose.onNodeWithText("Spróbuj ponownie").performClick()
        assertEquals("ponowienie po błędzie serwera", 1, actions)
    }

    @Test
    fun showsForbidden() {
        show(StaffProblem.FORBIDDEN)
        compose.onNodeWithText(FORBIDDEN).assertIsDisplayed()
        compose.onNodeWithText("Wróć do mapy").performClick()
        assertEquals("powrót do mapy bez uprawnień", 1, actions)
    }

    /** Brak sieci to ta sama linia co na innych ekranach: region aktywny, nie nagłówek. Wymagania: NFR-10, NFR-21 */
    @Test
    fun announcesOfflineProblem() {
        show(StaffProblem.OFFLINE)
        compose.onNodeWithText("Bez internetu").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))
        compose
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and hasAnyDescendant(hasText(LINE)))
            .assertIsDisplayed()
        compose
            .onNodeWithText(OFFLINE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.onNode(hasClickAction()).assertHeightIsAtLeast(CeleDotyku.minimum)
    }

    private fun show(problem: StaffProblem) {
        compose.setContent { DostepnyKampusTheme { StaffProblemMessage(problem = problem, onAction = { actions++ }) } }
    }

    private companion object {
        const val LINE = "Bez internetu"
        const val OFFLINE = "Ta czynność wymaga internetu. Połącz się z internetem i spróbuj ponownie."
        const val FORBIDDEN =
            "Nie masz już uprawnień do tej czynności. Jeśli to pomyłka, poproś Koordynatora o zaproszenie."
    }
}
