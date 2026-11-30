/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

/**
 * Nagłówek [header] nad przewijaną treścią [content]. W niskim oknie ([LayoutFit.isShortWindow]) nagłówek chowa się
 * przy przewijaniu treści w dół i wraca przy przewijaniu w górę, a treść zajmuje zwolnione miejsce; w wyższym oknie
 * nagłówek stoi przypięty. Treść przewija się sama, np. `verticalScroll`, i przekazuje przewinięcie dalej.
 *
 * Wymagania: NFR-52, NFR-20, NFR-22
 *
 * @param header nagłówek, np. tytuł z „Zamknij” albo pasek z „Wstecz”
 * @param modifier wymiary nagłówka z treścią
 * @param content treść pod nagłówkiem
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun HidingHeader(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isShort = currentLayoutFit().isShortWindow
    val state = rememberTopAppBarState()
    val behavior = TopAppBarDefaults.enterAlwaysScrollBehavior(state = state, canScroll = { isShort })
    val scroll = if (isShort) Modifier.nestedScroll(behavior.nestedScrollConnection) else Modifier
    Column(modifier.then(scroll)) {
        Box(
            Modifier.clipToBounds().layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                state.heightOffsetLimit = -placeable.height.toFloat()
                val offset = if (isShort) state.heightOffset.roundToInt() else 0
                layout(width = placeable.width, height = (placeable.height + offset).coerceAtLeast(0)) {
                    placeable.place(x = 0, y = offset)
                }
            },
        ) { header() }
        content()
    }
}
