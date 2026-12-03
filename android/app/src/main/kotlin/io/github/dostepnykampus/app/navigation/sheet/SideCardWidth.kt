/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation.sheet

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.app.R
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.layout.SideSheetWidth
import kotlin.math.roundToInt

private val HandleStrip = 24.dp
private val GripWidth = 4.dp

/** Szerokość karty V2 z boku mapy: [Narrow] to szerokość arkusza z boku, [Full] cała szerokość mapy. */
internal enum class SideWidth { Narrow, Full }

/**
 * Karta V2 [content] z boku mapy z pionowym uchwytem na lewej krawędzi i dwiema szerokościami: wąską arkusza
 * z boku i całą mapą ([isExpanded]). Dotknięcie uchwytu albo akcja TalkBack przełącza szerokość, przeciągnięcie
 * idzie za palcem i staje na bliższej szerokości albo w stronę rzutu, a „Wstecz” zwija rozwiniętą kartę. Każdą
 * zmianę szerokości zgłasza [onExpandedChange].
 *
 * Wymagania: N9, NFR-17, NFR-18, NFR-22, NFR-51
 */
@Composable
internal fun ResizableSideCard(
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    val state = remember { AnchoredDraggableState(if (isExpanded) SideWidth.Full else SideWidth.Narrow) }
    val narrow = with(LocalDensity.current) { SideSheetWidth.toPx() }
    val currentOnChange by rememberUpdatedState(onExpandedChange)
    LaunchedEffect(state) {
        snapshotFlow { state.settledValue }.collect { currentOnChange(it == SideWidth.Full) }
    }
    LaunchedEffect(isExpanded) {
        val target = if (isExpanded) SideWidth.Full else SideWidth.Narrow
        if (state.settledValue != target && state.anchors.hasPositionFor(target)) state.animateTo(target)
    }
    SheetBackHandler(isEnabled = isExpanded) { if (it == BackGesture.Completed) onExpandedChange(false) }
    Layout(
        content = {
            WidthHandle(state = state, onToggle = { onExpandedChange(!isExpanded) })
            Box { content() }
        },
        modifier = Modifier.fillMaxHeight(),
    ) { (handle, body), constraints ->
        val full = constraints.maxWidth.toFloat().coerceAtLeast(narrow)
        state.updateAnchors(
            DraggableAnchors {
                SideWidth.Narrow at narrow
                SideWidth.Full at full
            },
        )
        val offset = state.offset
        val shownWidth = if (offset.isNaN()) narrow else offset
        val width = shownWidth.roundToInt().coerceIn(minimumValue = 0, maximumValue = constraints.maxWidth)
        val height = constraints.maxHeight
        val strip = HandleStrip.roundToPx()
        val target = handle.measure(Constraints.fixed(width = CeleDotyku.minimum.roundToPx(), height = height))
        val shown = body.measure(Constraints.fixed(width = (width - strip).coerceAtLeast(0), height = height))
        layout(width, height) {
            shown.place(x = strip, y = 0)
            target.place(x = 0, y = 0)
        }
    }
}

@Composable
private fun WidthHandle(state: AnchoredDraggableState<SideWidth>, onToggle: () -> Unit) {
    val label = stringResource(R.string.szerokosc_karty)
    val stateWord = stringResource(state.currentValue.word())
    val action = stringResource(if (state.currentValue == SideWidth.Full) R.string.zwin else R.string.rozwin)
    Box(
        modifier =
            Modifier
                .anchoredDraggable(state = state, orientation = Orientation.Horizontal, reverseDirection = true)
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics {
                    contentDescription = label
                    stateDescription = stateWord
                    customActions =
                        listOf(
                            CustomAccessibilityAction(action) {
                                onToggle()
                                true
                            },
                        )
                },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = (HandleStrip - GripWidth) / 2)
                .size(width = GripWidth, height = 32.dp)
                .background(MaterialTheme.colorScheme.outline, CircleShape),
        )
    }
}

@StringRes
private fun SideWidth.word(): Int =
    when (this) {
        SideWidth.Narrow -> R.string.szerokosc_waska
        SideWidth.Full -> R.string.szerokosc_cala
    }
