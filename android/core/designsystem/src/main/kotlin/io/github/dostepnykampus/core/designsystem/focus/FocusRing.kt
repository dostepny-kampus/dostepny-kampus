/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.focus

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.Obramowania

/**
 * Wskaźnik fokusu klawiatury: gdy następny element z fokusem w łańcuchu modyfikatorów go ma, wokół elementu stoi
 * ramka w kolorze [color] o grubości [Obramowania.fokus], [Obramowania.fokusOdstep] od jego krawędzi, w kształcie
 * [shape]. Bez fokusu, a także z fokusem nadanym w trybie dotyku (np. z kodu dla czytnika ekranu), modyfikator
 * niczego nie rysuje. Ramka leży poza granicami elementu i nie zmienia jego układu; przy [inset] większym od zera
 * leży o [inset] głębiej, dla elementu przyciętego przez rodzica.
 *
 * Wymagania: NFR-15, NFR-16
 */
public fun Modifier.focusRing(color: Color, shape: Shape, inset: Dp = 0.dp): Modifier =
    this then FocusRingElement(color, shape, inset)

private data class FocusRingElement(val color: Color, val shape: Shape, val inset: Dp) :
    ModifierNodeElement<FocusRingNode>() {
    override fun create(): FocusRingNode = FocusRingNode(color, shape, inset)

    override fun update(node: FocusRingNode) {
        node.color = color
        node.shape = shape
        node.inset = inset
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "focusRing"
        properties["color"] = color
        properties["shape"] = shape
        properties["inset"] = inset
    }
}

private class FocusRingNode(var color: Color, var shape: Shape, var inset: Dp) :
    Modifier.Node(),
    FocusEventModifierNode,
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private var isFocused = false

    override fun onFocusEvent(focusState: FocusState) {
        if (isFocused != focusState.isFocused) {
            isFocused = focusState.isFocused
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (isFocused && currentValueOf(LocalInputModeManager).inputMode == InputMode.Keyboard) {
            val stroke = Obramowania.fokus.toPx()
            val gap = Obramowania.fokusOdstep.toPx() + stroke / 2 - inset.toPx()
            val ring = Size(width = size.width + 2 * gap, height = size.height + 2 * gap)
            val outline = shape.createOutline(ring, layoutDirection, this)
            translate(left = -gap, top = -gap) { drawOutline(outline, color, style = Stroke(stroke)) }
        }
    }
}
