/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.feature.map.camera.MapMotion
import kotlin.math.roundToInt

/** Znacznik testowy obrazu zamkniętego arkusza z boku, który zjeżdża za prawą krawędź. */
internal const val CLOSING_SIDE_SHEET_TAG = "zamykany_arkusz_z_boku"

private const val SIDE_SLIDE_MILLIS = 300
private val SideSlide =
    tween<Float>(durationMillis = SIDE_SLIDE_MILLIS, easing = CubicBezierEasing(a = 0.2f, b = 0f, c = 0f, d = 1f))

/**
 * Mapa [scene] na całą szerokość i nad nią arkusze [side] przy prawej krawędzi, pod nagłówkiem kończącym się na [top];
 * widok mapy nie zmienia rozmiaru przy otwarciu ani zamknięciu arkusza. Otwarty arkusz wjeżdża od prawej krawędzi
 * z najbliższym ruchem mapy z [motion], zamknięty zjeżdża za nią jako ostatni obraz treści; zmiana treści nie wjeżdża.
 * Nakładka [overlay] stoi na wolnej części obok arkusza. Nad arkuszem pas wysokości nagłówka ma jego tło i linię.
 * Mapa i nakładka dostają górny odstęp okna zużyty, a arkusz tylko pod nagłówkiem: bez nagłówka arkusz sięga górnej
 * krawędzi okna i sam odsuwa treść od paska stanu.
 *
 * Wymagania: N2, N4, NFR-22, NFR-51, NFR-53, NFR-56
 *
 * @param side arkusze z boku mapy; `null`, gdy arkusze stoją od dołu i rysuje je sama mapa
 * @param top dół nagłówka nad mapą; `null`, gdy nagłówka nie ma
 * @param onMapSize wolna część mapy obok arkusza z boku
 * @param scene widok mapy na całą szerokość
 * @param modifier wymiary mapy
 * @param motion ruchy kamery, z którymi wjeżdża arkusz; `null` bez kamery
 * @param overlay nakładka na wolnej części mapy
 */
@Composable
internal fun MapBesideSheet(
    side: (@Composable BoxScope.() -> Unit)?,
    top: Dp?,
    onMapSize: (UncoveredMap) -> Unit,
    scene: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    motion: MapMotion? = null,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bandHeight = top ?: 0.dp
    val band = Modifier.headerBand(height = bandHeight, band = scheme.surface, line = scheme.outlineVariant)
    val free = Modifier.onPlaced { onMapSize(it.uncovered()) }
    val hidden = rememberHiddenSidePart(isShown = side != null, motion = motion)
    val isLeaving by remember { derivedStateOf { hidden.value < 1f } }
    val picture = rememberGraphicsLayer()
    val underTop = Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
    val sheet =
        Modifier
            .recorded(picture)
            .fillMaxHeight()
            .padding(top = bandHeight)
            .then(if (top != null) underTop else Modifier)
    val bandPx = with(LocalDensity.current) { bandHeight.roundToPx() }
    val policy = remember(bandPx) { BesideLayout(bandHeight = bandPx) { hidden.value } }
    Layout(
        contents =
            listOf(
                { Box(Modifier.fillMaxSize().then(underTop), content = scene) },
                { Box(modifier = free.then(underTop), content = overlay) },
                { if (side != null && top != null) Box(modifier = band) },
                { side?.let { Box(modifier = sheet, content = it) } },
                { if (side == null && isLeaving) ClosingSide(picture) },
            ),
        modifier = modifier,
        measurePolicy = policy,
    )
}

@Composable
private fun rememberHiddenSidePart(isShown: Boolean, motion: MapMotion?): Animatable<Float, AnimationVector1D> {
    val hidden = remember { Animatable(if (isShown) 0f else 1f) }
    val after = remember(isShown) { motion?.moves ?: 0 }
    LaunchedEffect(isShown) {
        val target = if (isShown) 0f else 1f
        if (isShown && motion != null) {
            motion.slide(value = hidden, target = target, after = after, fallback = SideSlide)
        } else {
            hidden.animateTo(targetValue = target, animationSpec = SideSlide)
        }
    }
    return hidden
}

private enum class BesideSlot { Map, Overlay, Band, Sheet, Closing }

/**
 * Układ mapy z arkuszem z boku: mapa na całą szerokość, nakładka obok arkusza, pas nagłówka wysoki na [bandHeight]
 * px nad arkuszem i arkusz albo obraz zamkniętego arkusza przesunięty za prawą krawędź o część [hidden] swojej
 * szerokości. Przesunięcie czytane przy rozmieszczaniu nie mierzy układu na nowo.
 */
private class BesideLayout(private val bandHeight: Int, private val hidden: () -> Float) : MultiContentMeasurePolicy {
    private var lastWidth = 0
    private var lastHeight = 0

    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val sheets = measurables[BesideSlot.Sheet.ordinal].map { it.measure(constraints.copy(minWidth = 0)) }
        val end = sheets.maxOfOrNull { it.width } ?: 0
        sheets.firstOrNull()?.let { sheet ->
            lastWidth = sheet.width
            lastHeight = sheet.height
        }
        val whole = Constraints.fixed(width = width, height = height)
        val maps = measurables[BesideSlot.Map.ordinal].map { it.measure(whole) }
        val beside = Constraints.fixed(width = (width - end).coerceAtLeast(0), height = height)
        val panels = measurables[BesideSlot.Overlay.ordinal].map { it.measure(beside) }
        val strip = Constraints.fixed(width = end, height = bandHeight)
        val bands = measurables[BesideSlot.Band.ordinal].map { it.measure(strip) }
        val last = Constraints.fixed(width = lastWidth, height = lastHeight)
        val gone = measurables[BesideSlot.Closing.ordinal].map { it.measure(last) }
        return layout(width, height) {
            (maps + panels).forEach { it.place(x = 0, y = 0) }
            bands.forEach { it.place(x = width - end, y = 0) }
            val shift = (hidden() * lastWidth).roundToInt()
            (sheets + gone).forEach { it.place(x = width - it.width + shift, y = 0) }
        }
    }
}

@Composable
private fun ClosingSide(picture: GraphicsLayer) {
    Box(
        Modifier
            .testTag(CLOSING_SIDE_SHEET_TAG)
            .semantics { hideFromAccessibility() }
            .drawWithContent { drawLayer(picture) },
    )
}

private fun Modifier.recorded(picture: GraphicsLayer): Modifier =
    drawWithContent {
        val content = this
        picture.record { content.drawContent() }
        drawLayer(picture)
    }

private fun LayoutCoordinates.uncovered(): UncoveredMap {
    val parent = parentLayoutCoordinates ?: this
    return UncoveredMap(size = size, end = parent.size.width - size.width)
}

/**
 * Wolna część mapy obok arkusza z boku: rozmiar [size] i pas [end] zasłonięty arkuszem przy prawej krawędzi, oba
 * w pikselach; bez arkusza z boku pas ma 0.
 *
 * Wymagania: NFR-51, NFR-53
 */
internal data class UncoveredMap(val size: IntSize = IntSize.Zero, val end: Int = 0)

private fun Modifier.headerBand(height: Dp, band: Color, line: Color): Modifier =
    drawBehind {
        val bottom = height.toPx()
        val stroke = Obramowania.ramka.toPx()
        drawRect(color = band, size = Size(width = size.width, height = bottom))
        drawRect(
            color = line,
            topLeft = Offset(x = 0f, y = bottom - stroke),
            size = Size(width = size.width, height = stroke),
        )
    }
