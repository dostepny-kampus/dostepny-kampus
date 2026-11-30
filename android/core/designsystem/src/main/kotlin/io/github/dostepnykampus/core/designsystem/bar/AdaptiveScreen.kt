/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.bar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.layout.HeaderedPane

/** Położenie czynności, które przewijają się z treścią. */
public enum class ScrollingActions {
    /** Bezpośrednio za nagłówkiem, przed pierwszą grupą. */
    BEFORE_CONTENT,

    /** Za ostatnią grupą treści. */
    AFTER_CONTENT,
}

/**
 * Nagłówek [header], przewijana treść [content] i pas czynności [actions] na całą wysokość, ułożone przez
 * [HeaderedPane]. Pas, który nie stoi przypięty, przewija się z treścią w miejscu [scrollingActions]. Treść nie może
 * mieć własnego przewijania pionowego. [modifier] powinien uwzględniać wcięcia systemowe. Zmiana [contentKey]
 * rozpoczyna przewijanie nowej treści od początku.
 *
 * Wymagania: NFR-52
 */
@Composable
public fun AdaptiveScreen(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
    contentKey: Any? = Unit,
    scrollingActions: ScrollingActions = ScrollingActions.BEFORE_CONTENT,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = key(contentKey) { rememberScrollState() }
    HeaderedPane(header = header, modifier = modifier.fillMaxSize(), actions = actions) {
        val pane = this
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)) {
            if (scrollingActions == ScrollingActions.BEFORE_CONTENT) pane.UnpinnedActions()
            content()
            if (scrollingActions == ScrollingActions.AFTER_CONTENT) pane.UnpinnedActions()
        }
    }
}
