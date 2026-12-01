/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.Obramowania

/**
 * Mapa [scene] na całą szerokość i nad nią arkusze [side] przy prawej krawędzi, pod nagłówkiem kończącym się na [top].
 * Arkusz z boku leży nad mapą jak arkusz od dołu, więc widok mapy nie zmienia rozmiaru przy otwarciu ani zamknięciu
 * arkusza. Nakładka [overlay] z przyciskami mapy i podpisem OSM stoi na wolnej części obok arkusza zmierzonego w tym
 * samym przebiegu układu. Nad arkuszem pas wysokości nagłówka ma jego tło i dolną linię, więc nagłówek ciągnie się
 * do prawej krawędzi.
 *
 * Wymagania: NFR-22, NFR-51, NFR-53
 *
 * @param side arkusze z boku mapy; `null`, gdy arkusze stoją od dołu i rysuje je sama mapa
 * @param top dół nagłówka nad mapą; `null`, gdy nagłówka nie ma
 * @param onMapSize wolna część mapy obok arkusza z boku
 * @param scene widok mapy na całą szerokość
 * @param modifier wymiary mapy
 * @param overlay nakładka na wolnej części mapy
 */
@Composable
internal fun MapBesideSheet(
    side: (@Composable BoxScope.() -> Unit)?,
    top: Dp?,
    onMapSize: (UncoveredMap) -> Unit,
    scene: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val band = Modifier.headerBand(height = top ?: 0.dp, band = scheme.surface, line = scheme.outlineVariant)
    val free = Modifier.onPlaced { onMapSize(it.uncovered()) }
    val sheet = Modifier.fillMaxHeight().then(band).padding(top = top ?: 0.dp)
    Layout(
        contents =
            listOf(
                { Box(Modifier.fillMaxSize(), content = scene) },
                { Box(modifier = free, content = overlay) },
                // TODO(#4814): wjazd i zjazd arkusza z boku przesunięciem jak arkusz od dołu.
                { side?.let { Box(modifier = sheet, content = it) } },
            ),
        modifier = modifier,
    ) { (maps, overlays, sides), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val sheets = sides.map { it.measure(constraints.copy(minWidth = 0)) }
        val end = sheets.maxOfOrNull { it.width } ?: 0
        val shown = maps.map { it.measure(Constraints.fixed(width = width, height = height)) }
        val beside = Constraints.fixed(width = (width - end).coerceAtLeast(0), height = height)
        val panels = overlays.map { it.measure(beside) }
        layout(width, height) {
            shown.forEach { it.place(x = 0, y = 0) }
            panels.forEach { it.place(x = 0, y = 0) }
            sheets.forEach { it.place(x = width - it.width, y = 0) }
        }
    }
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
