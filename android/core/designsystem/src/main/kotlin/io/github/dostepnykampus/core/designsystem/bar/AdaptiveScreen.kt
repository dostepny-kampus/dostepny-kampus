/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.bar

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo

private const val FIXED_HEIGHT_FRACTION = 0.25f

/** Położenie czynności, które przewijają się z treścią. */
public enum class ScrollingActions {
    /** Bezpośrednio za nagłówkiem, przed pierwszą grupą. */
    BEFORE_CONTENT,

    /** Za ostatnią grupą treści. */
    AFTER_CONTENT,
}

/**
 * Mierzy [header] i [actions] i pozostawia je poza przewijaniem, gdy razem mieszczą się w 25% wysokości bieżącego
 * okna po odjęciu miejsca zajętego poza układem, przy każdej skali czcionki. Inaczej przewija je razem z [content].
 * Treść nie może mieć własnego przewijania pionowego. [modifier] powinien uwzględniać wcięcia systemowe. Zmiana
 * [contentKey] rozpoczyna przewijanie nowej treści od początku. [scrollingActions] określa położenie
 * czynności w przewijanej kolumnie, zawsze za nagłówkiem.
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
    val windowHeight = LocalWindowInfo.current.containerSize.height
    var headerHeight by remember { mutableIntStateOf(0) }
    var actionsHeight by remember { mutableIntStateOf(0) }
    val scroll = key(contentKey) { rememberScrollState() }
    val currentHeader by rememberUpdatedState(header)
    val currentActions by rememberUpdatedState(actions)
    val controls =
        remember {
            MovableControls(
                header = {
                    Box(Modifier.fillMaxWidth().onSizeChanged { headerHeight = it.height }) {
                        currentHeader()
                    }
                },
                actions = {
                    Box(Modifier.fillMaxWidth().onSizeChanged { actionsHeight = it.height }) {
                        currentActions?.invoke()
                    }
                },
            )
        }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val outside = (windowHeight - constraints.maxHeight).coerceAtLeast(0)
        val budget = (windowHeight * FIXED_HEIGHT_FRACTION - outside).coerceAtLeast(0f)
        val isPinned = headerHeight > 0 && headerHeight + actionsHeight <= budget
        AdaptiveColumn(
            controls = controls,
            scroll = scroll,
            isPinned = isPinned,
            scrollingActions = scrollingActions,
            content = content,
        )
    }
}

private class MovableControls(header: @Composable () -> Unit, actions: @Composable () -> Unit) {
    val header = movableContentOf(header)
    val actions = movableContentOf(actions)
}

@Composable
private fun AdaptiveColumn(
    controls: MovableControls,
    scroll: ScrollState,
    isPinned: Boolean,
    scrollingActions: ScrollingActions,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isBeforeContent = !isPinned && scrollingActions == ScrollingActions.BEFORE_CONTENT
    val isAfterContent = !isPinned && scrollingActions == ScrollingActions.AFTER_CONTENT
    Column {
        if (isPinned) controls.header()
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)) {
            if (!isPinned) controls.header()
            if (isBeforeContent) controls.actions()
            content()
            if (isAfterContent) controls.actions()
        }
        if (isPinned) controls.actions()
    }
}
