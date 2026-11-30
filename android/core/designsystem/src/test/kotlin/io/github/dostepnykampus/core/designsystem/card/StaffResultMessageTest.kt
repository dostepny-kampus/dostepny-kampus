/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onNodeWithText
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TITLE = "Zapisano w telefonie."
private const val MESSAGE = "Wyślemy po powrocie sieci."

/**
 * Wynik czynności: tytuł z objaśnieniem oraz ogłaszanie zmiany treści tylko wtedy, gdy wynik ma być ogłoszony.
 *
 * Wymagania: NFR-18
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class StaffResultMessageTest {
    @get:Rule
    val compose = createComposeRule()

    /** Tytuł i objaśnienie są widoczne razem. */
    @Test
    fun showsTitleAndMessage() {
        show { StaffResultMessage(title = TITLE, message = MESSAGE) }
        compose.onNodeWithText(TITLE).assertExists("tytuł wyniku jest widoczny")
        compose.onNodeWithText(MESSAGE).assertExists("objaśnienie wyniku jest widoczne")
    }

    /** Wynik z ogłoszeniem jest regionem na żywo z uprzejmym ogłoszeniem. */
    @Test
    fun announcedResultIsLiveRegion() {
        show { StaffResultMessage(title = TITLE, message = MESSAGE) }
        compose.onAllNodes(politeLiveRegion()).assertCountEquals(1, "wynik z ogłoszeniem ma region na żywo")
    }

    /** Wynik bez ogłoszenia nie jest regionem na żywo, ale tytuł nadal jest widoczny. */
    @Test
    fun silentResultNotLiveRegion() {
        show { StaffResultMessage(title = TITLE, isAnnounced = false) }
        compose.onNodeWithText(TITLE).assertExists("tytuł wyniku bez ogłoszenia jest widoczny")
        compose.onAllNodes(politeLiveRegion()).assertCountEquals(0, "wynik bez ogłoszenia nie ma regionu na żywo")
    }

    private fun politeLiveRegion() =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { DostepnyKampusTheme(content = content) }
    }
}
