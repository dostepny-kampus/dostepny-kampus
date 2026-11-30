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
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import io.github.dostepnykampus.core.designsystem.Obramowania

/**
 * Wskaźnik fokusu klawiatury: gdy następny element z fokusem w łańcuchu modyfikatorów go ma, wokół elementu stoi
 * ramka w kolorze [color] o grubości [Obramowania.fokus], [Obramowania.fokusOdstep] od jego krawędzi, w kształcie
 * [shape]. Bez fokusu modyfikator niczego nie rysuje. Ramka leży poza granicami elementu i nie zmienia jego układu.
 *
 * Wymagania: NFR-15, NFR-16
 */
public fun Modifier.focusRing(color: Color, shape: Shape): Modifier = this then FocusRingElement(color, shape)

private data class FocusRingElement(val color: Color, val shape: Shape) : ModifierNodeElement<FocusRingNode>() {
    override fun create(): FocusRingNode = FocusRingNode(color, shape)

    override fun update(node: FocusRingNode) {
        node.color = color
        node.shape = shape
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "focusRing"
        properties["color"] = color
        properties["shape"] = shape
    }
}

private class FocusRingNode(var color: Color, var shape: Shape) :
    Modifier.Node(),
    FocusEventModifierNode,
    DrawModifierNode {
    private var isFocused = false

    override fun onFocusEvent(focusState: FocusState) {
        if (isFocused != focusState.isFocused) {
            isFocused = focusState.isFocused
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (isFocused) {
            val stroke = Obramowania.fokus.toPx()
            val gap = Obramowania.fokusOdstep.toPx() + stroke / 2
            val ring = Size(width = size.width + 2 * gap, height = size.height + 2 * gap)
            val outline = shape.createOutline(ring, layoutDirection, this)
            translate(left = -gap, top = -gap) { drawOutline(outline, color, style = Stroke(stroke)) }
        }
    }
}
