/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.icon.AssistantIconButton
import io.github.dostepnykampus.core.designsystem.icon.AssistantPillButton

private val FieldMinWidthAtUnitFontScale = 240.dp

/**
 * Przycisk terenu [button] w wierszu nagłówka V1 w niskim oknie i jego sam wygląd [probe] do pomiaru; [onFit]
 * dostaje po każdym pomiarze, czy przycisk zmieścił się przed polem. Wymagania: N2
 */
internal data class HeaderArea(
    val button: @Composable () -> Unit,
    val probe: @Composable () -> Unit,
    val onFit: (Boolean) -> Unit,
)

private enum class RowSlot { Probe, Area, Field, End }

/**
 * Wiersz nagłówka: [area] na początku, pole [field] i [end] na końcu, z odstępem [gap]. Przycisk terenu staje
 * w wierszu tylko wtedy, gdy pole mieści podpowiedź: zostaje szersze niż 240 dp razy skala czcionki; inaczej
 * wiersz ma samo pole i [end], a [HeaderArea.onFit] dostaje `false`, więc przycisk zostaje na mapie. Decyduje
 * pomiar, nie orientacja.
 *
 * Wymagania: N2, NFR-19, NFR-22
 */
@Composable
internal fun FieldRowWithArea(
    area: HeaderArea?,
    field: @Composable () -> Unit,
    end: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    gap: Dp = Odstepy.s,
) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val space = gap.roundToPx()
        val ends = subcompose(RowSlot.End, end).map { it.measure(loose) }
        val endWidth = ends.maxOfOrNull { it.width }?.plus(space) ?: 0
        val probe =
            area?.let { slot ->
                subcompose(RowSlot.Probe) { Box(Modifier.clearAndSetSemantics {}) { slot.probe() } }
                    .map { it.measure(loose) }
            }
        val areaWidth = probe?.maxOfOrNull { it.width }?.plus(space) ?: 0
        val fieldMin = FieldMinWidthAtUnitFontScale.toPx() * fontScale
        val isFitting = area != null && constraints.maxWidth - endWidth - areaWidth >= fieldMin
        area?.onFit(isFitting)
        val button = area?.button.takeIf { isFitting }
        val starts = button?.let { subcompose(RowSlot.Area, it).map { node -> node.measure(loose) } }.orEmpty()
        val startWidth = if (isFitting) areaWidth else 0
        val fieldWidth = (constraints.maxWidth - endWidth - startWidth).coerceAtLeast(0)
        val fields = subcompose(RowSlot.Field, field).map { it.measure(Constraints.fixedWidth(fieldWidth)) }
        val height = (starts + fields + ends).maxOfOrNull { it.height } ?: 0
        layout(constraints.maxWidth, height) {
            placeCentred(starts, x = 0, height = height)
            placeCentred(fields, x = startWidth, height = height)
            placeCentred(ends, x = constraints.maxWidth - endWidth + space, height = height)
        }
    }
}

private fun Placeable.PlacementScope.placeCentred(nodes: List<Placeable>, x: Int, height: Int) {
    nodes.forEach { it.placeRelative(x = x, y = (height - it.height) / 2) }
}

/**
 * Pole wyszukiwania [field] z opcjonalnym okrągłym przyciskiem asystenta obok niego (portret 100%).
 *
 * Wymagania: US4.2, NFR-17
 */
@Composable
internal fun FieldWithAssistant(
    field: @Composable () -> Unit,
    assistantDescription: String,
    onAssistantClick: (() -> Unit)?,
) {
    if (onAssistantClick == null) {
        field()
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
        ) {
            Box(Modifier.weight(1f)) { field() }
            AssistantIconButton(onClick = onAssistantClick, contentDescription = assistantDescription)
        }
    }
}

/**
 * Wiersz końca nagłówka w niskim oknie: pigułka asystenta (gdy [onAssistantClick] podane) przed [toggle].
 *
 * Wymagania: US4.2, NFR-20
 */
@Composable
internal fun HeaderEndWithAssistant(
    assistantLabel: String,
    onAssistantClick: (() -> Unit)?,
    toggle: @Composable () -> Unit,
) {
    if (onAssistantClick == null) {
        toggle()
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
        ) {
            AssistantPillButton(onClick = onAssistantClick, label = assistantLabel)
            toggle()
        }
    }
}
