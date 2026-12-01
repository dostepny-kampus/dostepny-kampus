/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.R
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.core.designsystem.layout.LayoutFit
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import kotlinx.coroutines.launch

/**
 * Opcja wyboru piętra.
 *
 * @property key identyfikator opcji, np. id piętra z danych PWr albo numer piętra
 * @property label napis opcji, np. „Parter”, „1 piętro”, „Nie wiem”; w kolumnie czyta go TalkBack
 * @property short napis opcji w kolumnie pięter, np. „1” dla „1 piętro”
 */
public data class FloorOption(val key: String, val label: String, val short: String = label)

/**
 * Opcje wyboru piętra od góry listy albo od początku wiersza.
 *
 * @property items opcje w kolejności pokazania
 */
public data class FloorOptions(val items: List<FloorOption>)

/** Układ wyboru piętra (wymagania wspólne). */
public enum class FloorPickerLayout {
    /** Lista przycisków na całą szerokość: pytanie o piętro jest jedyną treścią kroku (V4). */
    LIST,

    /** Chipy w zawijanym wierszu: piętro jest jednym z pól formularza (C2). */
    CHIPS,

    /** Kolumna z napisem „Piętro” jak przyciski windy, wybrane w kółku: przełącznik planu na mapie (V1). */
    COLUMN,
}

/**
 * Wspólny wybór piętra na V4, C2 i V1. TalkBack czyta grupę jako wybór jednej opcji z rolą przycisku opcji i stanem
 * „wybrane”. W niskim oknie, gdy wszystkie piętra nie mieszczą się w jednej kolumnie, kolumna układa je w dwóch
 * kolumnach jak panel windy (od dołu i od lewej), zachowując kolejność TalkBack od najwyższego piętra. Szewrony
 * przy krawędzi z ukrytymi piętrami są przyciskami 48 dp przewijającymi o jeden rząd.
 *
 * Wymagania: US4.5, US7.2, NFR-18, NFR-21, NFR-17, NFR-20, NFR-22, US16.1
 *
 * @param options opcje do wyboru
 * @param selectedKey klucz wybranej opcji albo `null`, gdy nic nie wybrano
 * @param onSelect wybrana opcja
 * @param layout lista na całą szerokość, chipy albo kolumna
 * @param modifier modyfikator zewnętrzny
 */
@Composable
public fun FloorPicker(
    options: FloorOptions,
    selectedKey: String?,
    onSelect: (FloorOption) -> Unit,
    layout: FloorPickerLayout,
    modifier: Modifier = Modifier,
) {
    val spacing = Arrangement.spacedBy(Odstepy.s)
    when (layout) {
        FloorPickerLayout.LIST -> {
            Column(modifier = modifier.selectableGroup(), verticalArrangement = spacing) {
                options.items.forEach { option ->
                    FloorChoice(
                        option = option,
                        isSelected = option.key == selectedKey,
                        onSelect = onSelect,
                        modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.przycisk),
                    )
                }
            }
        }

        FloorPickerLayout.CHIPS -> {
            FlowRow(
                modifier = modifier.selectableGroup(),
                horizontalArrangement = spacing,
                verticalArrangement = spacing,
            ) {
                options.items.forEach { option ->
                    FloorChoice(
                        option = option,
                        isSelected = option.key == selectedKey,
                        onSelect = onSelect,
                        modifier = Modifier.heightIn(min = CeleDotyku.minimum),
                    )
                }
            }
        }

        FloorPickerLayout.COLUMN -> {
            FloorColumn(options = options, selectedKey = selectedKey, onSelect = onSelect, modifier = modifier)
        }
    }
}

@Composable
private fun FloorColumn(
    options: FloorOptions,
    selectedKey: String?,
    onSelect: (FloorOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val fit = currentLayoutFit()
    var viewportHeight by remember { mutableIntStateOf(Int.MAX_VALUE) }
    val density = LocalDensity.current
    val singleColumnHeight =
        with(density) {
            val count = options.items.size
            (CeleDotyku.minimum * count + Odstepy.xs * (count + 1)).roundToPx()
        }
    val isTwoColumns = fit == LayoutFit.ShortWindow && options.items.size > 1 && viewportHeight < singleColumnHeight
    val dividerWidth = if (isTwoColumns) CeleDotyku.minimum * TWO_COLUMNS + Odstepy.xs else CeleDotyku.minimum
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerLowest,
        contentColor = colors.onSurface,
        border = BorderStroke(Obramowania.ramka, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(Odstepy.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.pietro_kolumna),
                modifier = Modifier.padding(Odstepy.xs).semantics { heading() },
                style = MaterialTheme.typography.labelLarge,
            )
            HorizontalDivider(modifier = Modifier.width(dividerWidth), color = colors.outlineVariant)
            FloorCircles(
                options = options,
                selectedKey = selectedKey,
                isTwoColumns = isTwoColumns,
                onSelect = onSelect,
                onViewportHeight = { height -> viewportHeight = height },
                modifier = Modifier.weight(weight = 1f, fill = false),
            )
        }
    }
}

@Composable
private fun FloorCircles(
    options: FloorOptions,
    selectedKey: String?,
    isTwoColumns: Boolean,
    onSelect: (FloorOption) -> Unit,
    onViewportHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var floorHeight by remember { mutableIntStateOf(0) }
    val rowStep =
        (if (floorHeight > 0) floorHeight else with(density) { CeleDotyku.minimum.roundToPx() }) +
            with(density) { Odstepy.xs.roundToPx() }
    val padPx = with(density) { Odstepy.xs.roundToPx() }
    val hasAbove by remember(scroll, padPx) { derivedStateOf { scroll.canScrollBackward && scroll.value > padPx } }
    val hasBelow by
        remember(scroll, padPx) {
            derivedStateOf { scroll.canScrollForward && scroll.value < scroll.maxValue - padPx }
        }
    val arrowWidth = if (isTwoColumns) CeleDotyku.minimum * TWO_COLUMNS + Odstepy.xs else CeleDotyku.minimum
    Layout(
        content = {
            FloorGrid(
                options = options,
                selectedKey = selectedKey,
                isTwoColumns = isTwoColumns,
                onSelect = onSelect,
                onHeight = { height -> if (height > floorHeight) floorHeight = height },
                modifier = Modifier.verticalScroll(scroll),
            )
            if (hasAbove) {
                ScrollArrow(
                    isUp = true,
                    width = arrowWidth,
                    onClick = { scope.launch { scroll.animateScrollTo((scroll.value - rowStep).coerceAtLeast(0)) } },
                    modifier = Modifier.layoutId(ARROW_UP),
                )
            }
            if (hasBelow) {
                ScrollArrow(
                    isUp = false,
                    width = arrowWidth,
                    onClick = {
                        scope.launch { scroll.animateScrollTo((scroll.value + rowStep).coerceAtMost(scroll.maxValue)) }
                    },
                    modifier = Modifier.layoutId(ARROW_DOWN),
                )
            }
        },
        modifier = modifier.onSizeChanged { onViewportHeight(it.height) },
        measurePolicy = remember { CirclesPolicy { floorHeight } },
    )
}

@Composable
private fun FloorGrid(
    options: FloorOptions,
    selectedKey: String?,
    isTwoColumns: Boolean,
    onSelect: (FloorOption) -> Unit,
    onHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val order = remember(options.items) { options.items.withIndex().associate { (i, opt) -> opt.key to i.toFloat() } }
    Column(
        modifier =
            modifier
                .selectableGroup()
                .semantics { isTraversalGroup = true }
                .padding(vertical = Odstepy.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Odstepy.xs),
    ) {
        if (isTwoColumns) {
            elevatorRows(options.items).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Odstepy.xs)) {
                    pair.forEach { option ->
                        FloorCircle(
                            option = option,
                            isSelected = option.key == selectedKey,
                            order = order.getValue(option.key),
                            onSelect = onSelect,
                            onHeight = onHeight,
                        )
                    }
                    if (pair.size < TWO_COLUMNS) Spacer(Modifier.size(CeleDotyku.minimum))
                }
            }
        } else {
            options.items.forEach { option ->
                FloorCircle(
                    option = option,
                    isSelected = option.key == selectedKey,
                    order = order.getValue(option.key),
                    onSelect = onSelect,
                    onHeight = onHeight,
                )
            }
        }
    }
}

private fun elevatorRows(items: List<FloorOption>): List<List<FloorOption>> =
    items.reversed().chunked(TWO_COLUMNS).reversed()

private class CirclesPolicy(private val floorHeight: () -> Int) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val arrowMeasurables = measurables.filter { it.layoutId == ARROW_UP || it.layoutId == ARROW_DOWN }
        val floorMeasurable = measurables.first { it.layoutId == null }
        val arrowH = computeArrowHeight(constraints, arrowMeasurables.size)
        val arrowConstraints = constraints.copy(minWidth = 0, minHeight = arrowH, maxHeight = arrowH)
        val arrows = arrowMeasurables.map { it.measure(arrowConstraints) to it.layoutId }
        val upHeight = arrows.firstOrNull { (_, id) -> id == ARROW_UP }?.run { first.height } ?: 0
        val downHeight = arrows.firstOrNull { (_, id) -> id == ARROW_DOWN }?.run { first.height } ?: 0
        val floorMaxH =
            if (constraints.hasBoundedHeight) {
                (constraints.maxHeight - upHeight - downHeight).coerceAtLeast(0)
            } else {
                Constraints.Infinity
            }
        val floors = floorMeasurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = floorMaxH))
        val widest = maxOf(a = floors.width, b = arrows.maxOfOrNull { (placeable, _) -> placeable.width } ?: 0)
        val width = constraints.constrainWidth(widest)
        val height = constraints.constrainHeight(upHeight + floors.height + downHeight)
        return layout(width = width, height = height) {
            floors.placeRelative(x = (width - floors.width) / 2, y = upHeight)
            arrows.forEach { (placeable, id) ->
                val y = if (id == ARROW_DOWN) height - placeable.height else 0
                placeable.placeRelative(x = (width - placeable.width) / 2, y = y)
            }
        }
    }

    private fun MeasureScope.computeArrowHeight(constraints: Constraints, count: Int): Int =
        when {
            count == 0 -> {
                0
            }

            !constraints.hasBoundedHeight -> {
                CeleDotyku.minimum.roundToPx()
            }

            else -> {
                val full = CeleDotyku.minimum.roundToPx()
                val compact = CompactArrowHeight.roundToPx()
                val floor = floorHeight().takeIf { it > 0 } ?: full
                val available = (constraints.maxHeight - floor).coerceAtLeast(0)
                (available / count).coerceIn(minimumValue = compact, maximumValue = full)
            }
        }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        floorHeight() + CompactArrowHeight.roundToPx() * 2
}

@Composable
private fun ScrollArrow(isUp: Boolean, width: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(if (isUp) R.string.pietra_wyzej else R.string.pietra_nizej)
    Box(
        modifier =
            modifier
                .width(width)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .testTag(if (isUp) FLOORS_ABOVE_TAG else FLOORS_BELOW_TAG)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isUp) ChevronIcons.Up else ChevronIcons.Down,
            contentDescription = null,
            modifier = Modifier.size(ChevronIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FloorCircle(
    option: FloorOption,
    isSelected: Boolean,
    order: Float,
    onSelect: (FloorOption) -> Unit,
    onHeight: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shown = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val measured: (IntSize) -> Unit = { measuredSize ->
        size = measuredSize
        onHeight(measuredSize.height)
    }
    LaunchedEffect(isSelected, size) {
        if (isSelected && size != IntSize.Zero) {
            shown.bringIntoView(Rect(left = 0f, top = 0f, right = size.width.toFloat(), bottom = size.height.toFloat()))
        }
    }
    val mark =
        if (isSelected) {
            Modifier
                .background(colors.primaryContainer, CircleShape)
                .border(Obramowania.wybrane, colors.onPrimaryContainer, CircleShape)
        } else {
            Modifier
        }
    Box(
        modifier =
            Modifier
                .bringIntoViewRequester(shown)
                .onSizeChanged(measured)
                .sizeIn(minWidth = CeleDotyku.minimum, minHeight = CeleDotyku.minimum)
                .focusRing(colors.primary, CircleShape)
                .clip(CircleShape)
                .then(mark)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                .semantics {
                    contentDescription = option.label
                    traversalIndex = order
                },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = option.short,
            modifier = Modifier.padding(Odstepy.xs).clearAndSetSemantics {},
            color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun FloorChoice(
    option: FloorOption,
    isSelected: Boolean,
    onSelect: (FloorOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val border =
        if (isSelected) {
            BorderStroke(Obramowania.wybrane, colors.onPrimaryContainer)
        } else {
            BorderStroke(Obramowania.pole, colors.outline)
        }
    val shape = MaterialTheme.shapes.small
    Surface(
        modifier =
            modifier
                .focusRing(colors.primary, shape)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) }),
        shape = shape,
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLowest,
        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Odstepy.m, vertical = Odstepy.s),
            horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSelected) Text(text = CHECK, style = MaterialTheme.typography.labelLarge)
            Text(text = option.label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private const val CHECK = "✓"

private const val TWO_COLUMNS = 2

private val CompactArrowHeight = 20.dp

private val ChevronIconSize = 20.dp

private const val ARROW_UP = "szewron-w-gore"

private const val ARROW_DOWN = "szewron-w-dol"

/** Znacznik strzałki „wyżej są piętra” w kolumnie pięter. */
internal const val FLOORS_ABOVE_TAG: String = "pietra-wyzej"

/** Znacznik strzałki „niżej są piętra” w kolumnie pięter. */
internal const val FLOORS_BELOW_TAG: String = "pietra-nizej"
