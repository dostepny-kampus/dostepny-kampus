/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.bar.NavigationIcons
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.core.designsystem.submission.StatusIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val LABEL = "Moje zgłoszenia"
private const val ACTION_LABEL = "Pokaż na mapie"
private const val STATIC_LABEL = "Wejście główne"

/**
 * Wiersz nawigacji i szewrony kierunkowe: cel dotyku, rola przycisku, scalanie bez kliknięcia, odbicie ikon
 * kierunkowych i odwrócenie układu w RTL.
 *
 * Wymagania: NFR-17, NFR-18, NFR-21
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class NavigationRowTest {
    @get:Rule
    val compose = createComposeRule()

    private var clicks = 0

    /** Wiersz nawigacji ma rolę przycisku, etykietę czynności, co najmniej 48 dp wysokości i wywołuje akcję. */
    @Test
    fun callsActionOnClickAndHasMinimumHeight() {
        show {
            NavigationRow(
                label = LABEL,
                onClick = { clicks++ },
                leadingIcon = NavigationIcons.Account,
                onClickLabel = ACTION_LABEL,
            )
        }
        val node = compose.onNodeWithText(LABEL)
        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        val clickAction = node.fetchSemanticsNode().config[SemanticsActions.OnClick]
        assertEquals("Etykieta czynności wiersza zgadza się z przekazaną", ACTION_LABEL, clickAction.label)
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue("Wiersz ma mieć co najmniej 48 dp: $bounds", (bounds.bottom - bounds.top).value >= 48f)
        node.performClick()
        assertEquals("Dotknięcie wiersza wywołuje czynność raz", 1, clicks)
    }

    /** Wiersz bez onClick nie jest przyciskiem i scala treść dla TalkBack. */
    @Test
    fun mergesSemanticsWithoutClick() {
        show {
            NavigationRow(onClick = null) {
                Column {
                    Text(STATIC_LABEL)
                    Text("Opis dojścia")
                }
            }
        }
        val node = compose.onNodeWithText(STATIC_LABEL, substring = true).fetchSemanticsNode()
        assertFalse("Wiersz bez onClick nie ma roli przycisku", SemanticsProperties.Role in node.config)
        assertFalse("Wiersz bez onClick nie ma akcji kliknięcia", SemanticsActions.OnClick in node.config)
        val merged = node.config[SemanticsProperties.Text].map { it.text }
        assertEquals("Treść wiersza bez onClick scala się w jednym węźle", listOf(STATIC_LABEL, "Opis dojścia"), merged)
    }

    /** Poziome szewrony i strzałka otwarcia odbijają się w RTL, a pionowe szewrony pozostają bez odbicia. */
    @Test
    fun mirrorsDirectionIconsInRtl() {
        assertTrue("ChevronIcons.Right odbija się w RTL", ChevronIcons.Right.autoMirror)
        assertTrue("ChevronIcons.Left odbija się w RTL", ChevronIcons.Left.autoMirror)
        assertTrue("StatusIcons.Open odbija się w RTL", StatusIcons.Open.autoMirror)
        assertFalse("ChevronIcons.Up nie odbija się w RTL", ChevronIcons.Up.autoMirror)
        assertFalse("ChevronIcons.Down nie odbija się w RTL", ChevronIcons.Down.autoMirror)
    }

    /** W układzie RTL wiersz zachowuje pełną szerokość i wywołuje czynność. */
    @Test
    fun keepsFullWidthAndClickInRtl() {
        show(layoutDirection = LayoutDirection.Rtl) {
            NavigationRow(label = LABEL, onClick = { clicks++ }, leadingIcon = NavigationIcons.Account)
        }
        val node = compose.onNodeWithText(LABEL)
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue("W RTL wiersz zajmuje całą szerokość: $bounds", (bounds.right - bounds.left).value >= 359f)
        node.performClick()
        assertEquals("Dotknięcie wiersza w RTL wywołuje czynność raz", 1, clicks)
    }

    private fun show(layoutDirection: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                DostepnyKampusTheme(content = content)
            }
        }
    }
}
