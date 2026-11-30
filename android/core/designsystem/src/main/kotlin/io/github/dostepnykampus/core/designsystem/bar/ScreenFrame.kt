/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.bar

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.layout.HidingHeader
import io.github.dostepnykampus.core.designsystem.layout.readableWidth

/**
 * Ramka ekranu typu „Lista”: tło `surfaceContainer` na całe okno, kolumna czytania w szerokim oknie, wcięcia
 * systemowe i [BackHeader] z tytułem [title] i powrotem [onBack]. Pod nagłówkiem stoi [content], który przewija się
 * sam, np. lista pozycji; w niskim oknie nagłówek chowa się przy przewijaniu jak w [HidingHeader].
 *
 * Wymagania: NFR-51, NFR-52
 */
@Composable
public fun ListScreenFrame(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
        HidingHeader(
            header = { BackHeader(title = title, onBack = onBack) },
            modifier = Modifier.readableWidth().windowInsetsPadding(WindowInsets.safeDrawing),
            content = content,
        )
    }
}

/**
 * Ramka ekranu typu „Formularz albo krok” i „Ekran decyzji”: to samo tło, kolumna czytania i wcięcia co
 * [ListScreenFrame], a nagłówek [BackHeader] z [title] i [onBack] oraz pas [actions] układa [AdaptiveScreen] w
 * budżecie 25% wysokości okna. [contentKey] i [scrollingActions] znaczą to samo co w [AdaptiveScreen]; [content]
 * nie ma własnego przewijania pionowego.
 *
 * Wymagania: NFR-51, NFR-52
 */
@Composable
public fun ActionScreenFrame(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
    contentKey: Any? = Unit,
    scrollingActions: ScrollingActions = ScrollingActions.BEFORE_CONTENT,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
        AdaptiveScreen(
            header = { BackHeader(title = title, onBack = onBack) },
            modifier = Modifier.readableWidth().windowInsetsPadding(WindowInsets.safeDrawing),
            actions = actions,
            contentKey = contentKey,
            scrollingActions = scrollingActions,
            content = content,
        )
    }
}
