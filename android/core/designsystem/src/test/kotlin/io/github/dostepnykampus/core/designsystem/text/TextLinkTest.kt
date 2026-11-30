/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.text

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.Typografia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Odnośnik w tekście: kolor `primary` i podkreślenie; pogrubiony tylko odnośnik stojący sam w wierszu.
 *
 * Wymagania: NFR-15, NFR-18
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class TextLinkTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun underlinesLinkInSentence() {
        var styles: TextLinkStyles? = null
        var primary = Color.Unspecified
        compose.setContent {
            DostepnyKampusTheme {
                styles = linkStyles()
                primary = MaterialTheme.colorScheme.primary
            }
        }
        val span = styles?.style
        assertEquals("kolor odnośnika", primary, span?.color)
        assertEquals("podkreślenie odnośnika", TextDecoration.Underline, span?.textDecoration)
        assertNull("grubość odnośnika w zdaniu", span?.fontWeight)
    }

    @Test
    fun standaloneLinkIsEmphasized() {
        var styles: TextLinkStyles? = null
        compose.setContent { DostepnyKampusTheme { styles = linkStyles(isStandalone = true) } }
        val span = styles?.style
        assertEquals("grubość odnośnika w wierszu", Typografia.wyroznienieWaga, span?.fontWeight)
        assertEquals("podkreślenie odnośnika", TextDecoration.Underline, span?.textDecoration)
    }
}
