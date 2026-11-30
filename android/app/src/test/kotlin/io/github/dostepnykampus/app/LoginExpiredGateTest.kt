/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Pasek „Logowanie wygasło.” z „Zaloguj się”, gdy kolejka czeka po wygaśnięciu sesji albo serwer odmówił 401.
 *
 * Wymagania: BR-26, US14.4, NFR-18, NFR-52
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class LoginExpiredGateTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var isExpired by mutableStateOf(false)
    private var signIns = 0

    /** Scenariusz (częściowo): synchronizacja.feature: Wygasłe zalogowanie czeka na ponowne zalogowanie. */
    @Test
    fun showsBannerWhileExpired() {
        show()
        compose.onNodeWithText(EXPIRED).assertDoesNotExist()

        isExpired = true
        compose.onNodeWithText(EXPIRED).assertIsDisplayed()
        compose.onNodeWithText("Aplikacja").assertIsDisplayed()

        isExpired = false
        compose.onNodeWithText(EXPIRED).assertDoesNotExist()
    }

    /** Wiersz: „Zaloguj się” na pasku otwiera L1. Wymagania: US14.4 */
    @Test
    fun signsInFromBanner() {
        isExpired = true
        show()
        compose.onNodeWithText(SIGN_IN).performClick()
        assertEquals("dotknięcie „Zaloguj się”", 1, signIns)
    }

    /** TalkBack ogłasza napis paska jako komunikat stanu. Wymagania: NFR-18 */
    @Test
    fun announcesBanner() {
        isExpired = true
        show()
        compose
            .onNodeWithText(EXPIRED)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    /** Zwykła czcionka: napis i przycisk w jednym wierszu. Wymagania: NFR-52 */
    @Test
    fun keepsOneLine() {
        isExpired = true
        show()
        val text = compose.onNodeWithText(EXPIRED).getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText(SIGN_IN).getUnclippedBoundsInRoot()
        assertTrue("przycisk obok napisu", button.left >= text.right)
    }

    /** Czcionka 200 %: przycisk przechodzi pod napis. Wymagania: NFR-20, NFR-52 */
    @Test
    fun wrapsButtonAtLargeFont() {
        RuntimeEnvironment.setFontScale(2f)
        isExpired = true
        show()
        val text = compose.onNodeWithText(EXPIRED).getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText(SIGN_IN).getUnclippedBoundsInRoot()
        assertTrue("przycisk pod napisem", button.top >= text.bottom)
    }

    private fun show() {
        compose.setContent {
            DostepnyKampusTheme {
                LoginExpiredGate(isExpired = isExpired, onSignIn = { signIns++ }) {
                    Text("Aplikacja")
                }
            }
        }
    }

    private companion object {
        const val EXPIRED = "Logowanie wygasło."
        const val SIGN_IN = "Zaloguj się"
    }
}
