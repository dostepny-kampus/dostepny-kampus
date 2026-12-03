/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation.sheet

import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlin.math.abs

private const val RESTING_TOLERANCE_PX = 0.5f

/**
 * Zdejmuje z [state] martwy cel ruchu. Kotwice zmienione w trakcie rzutu bez celu zostawiają cel równy wysokości,
 * na której arkusz już stoi, i nic go potem nie zdejmuje. Z takim celem każde dotknięcie arkusza zaczyna
 * przeciąganie, więc przyciski karty nie reagują. Przeskok na tę samą wysokość zdejmuje cel; gdy palec akurat
 * przeciąga arkusz, przeskok ustępuje, a cel zdejmie następny spoczynek.
 *
 * Wymagania: US2.8, US2.1, NFR-53
 */
@Composable
internal fun DropStaleSheetTarget(state: AnchoredDraggableState<SheetHeight>) {
    LaunchedEffect(state) {
        snapshotFlow { state.isStuckAtRest() }.collect { isStuck ->
            if (isStuck) supervisorScope { launch { state.snapTo(state.settledValue) } }
        }
    }
}

private fun AnchoredDraggableState<SheetHeight>.isStuckAtRest(): Boolean {
    if (!isAnimationRunning || targetValue != settledValue) return false
    val resting = anchors.positionOf(settledValue)
    return !resting.isNaN() && abs(offset - resting) <= RESTING_TOLERANCE_PX
}
