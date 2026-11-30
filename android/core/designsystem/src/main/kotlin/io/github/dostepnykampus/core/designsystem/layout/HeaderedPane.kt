/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

private const val PINNED_HEIGHT_FRACTION = 0.25f

private val NoActions: @Composable () -> Unit = {}

/** Treść [HeaderedPane]: kolumna pod nagłówkiem z miejscem na pas czynności, który nie stoi przypięty. */
public interface HeaderedPaneScope : ColumnScope {
    /** Pas czynności w treści; nic nie rysuje, gdy pas stoi przypięty pod treścią albo go nie ma. */
    @Composable
    public fun UnpinnedActions()
}

/**
 * Nagłówek [header] nad treścią [content] i pas czynności [actions] pod nią. W niskim oknie
 * ([LayoutFit.isShortWindow]) nagłówek chowa się przy przewijaniu treści w dół i wraca przy przewijaniu w górę,
 * a treść zajmuje zwolnione miejsce; w wyższym oknie nagłówek stoi przypięty. Pas stoi przypięty, gdy mieści
 * się w 25% wysokości okna razem z miejscem zajętym poza układem i, w wyższym oknie, z nagłówkiem, przy każdej
 * skali czcionki; inaczej rysuje go [HeaderedPaneScope.UnpinnedActions] w treści. Treść przewija się sama,
 * np. `verticalScroll`, i przekazuje przewinięcie dalej.
 *
 * Wymagania: NFR-52, NFR-20, NFR-22
 *
 * @param header nagłówek, np. tytuł z „Zamknij” albo pasek z „Wstecz”
 * @param modifier wymiary nagłówka z treścią; powinien uwzględniać wcięcia systemowe
 * @param actions pas czynności; `null` bez pasa
 * @param content treść pod nagłówkiem
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun HeaderedPane(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
    content: @Composable HeaderedPaneScope.() -> Unit,
) {
    val isShort = currentLayoutFit().isShortWindow
    val state = rememberTopAppBarState()
    val behavior = TopAppBarDefaults.enterAlwaysScrollBehavior(state = state, canScroll = { isShort })
    val scroll = if (isShort) Modifier.nestedScroll(behavior.nestedScrollConnection) else Modifier
    val band = rememberActionsBand(actions)
    val windowHeight = LocalWindowInfo.current.containerSize.height
    var paneHeight by remember { mutableIntStateOf(Constraints.Infinity) }
    val outside = (windowHeight - paneHeight).coerceAtLeast(0)
    val budget = windowHeight * PINNED_HEIGHT_FRACTION - outside
    val reserved = if (isShort) 0 else band.headerHeight
    val isPinned = actions != null && band.isMeasured && reserved + band.height <= budget
    val unpinned = if (actions == null || isPinned) NoActions else band.bar
    Column(
        modifier.then(scroll).layout { measurable, constraints ->
            paneHeight = constraints.maxHeight
            val placeable = measurable.measure(constraints)
            layout(width = placeable.width, height = placeable.height) { placeable.place(x = 0, y = 0) }
        },
    ) {
        HidingSlot(state = state, isHiding = isShort, onHeight = { band.headerHeight = it }, content = header)
        PaneScope(column = this, unpinned = unpinned).content()
        if (isPinned) band.bar()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HidingSlot(
    state: TopAppBarState,
    isHiding: Boolean,
    onHeight: (Int) -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier.graphicsLayer { clip = isHiding && state.heightOffset < 0f }.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            state.heightOffsetLimit = -placeable.height.toFloat()
            onHeight(placeable.height)
            val offset = if (isHiding) state.heightOffset.roundToInt() else 0
            layout(width = placeable.width, height = (placeable.height + offset).coerceAtLeast(0)) {
                placeable.place(x = 0, y = offset)
            }
        },
    ) { content() }
}

@Composable
private fun rememberActionsBand(actions: (@Composable () -> Unit)?): ActionsBand {
    val current by rememberUpdatedState(actions)
    return remember { ActionsBand { current?.invoke() } }
}

private class ActionsBand(actions: @Composable () -> Unit) {
    var headerHeight by mutableIntStateOf(-1)
    var height by mutableIntStateOf(0)
    val isMeasured: Boolean get() = headerHeight >= 0 && height > 0
    val bar: @Composable () -> Unit =
        movableContentOf {
            Box(Modifier.fillMaxWidth().onSizeChanged { height = it.height }) { actions() }
        }
}

private class PaneScope(column: ColumnScope, private val unpinned: @Composable () -> Unit) :
    HeaderedPaneScope,
    ColumnScope by column {
    @Composable
    override fun UnpinnedActions() {
        unpinned()
    }
}
