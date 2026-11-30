/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.Obramowania

/**
 * Mapa [map] i obok niej miejsce arkuszy [side] przy prawej krawędzi, pod nagłówkiem kończącym się na [top].
 * Miejsce bez arkusza jest puste, więc mapa ma całą szerokość; z arkuszem mapa jest węższa o jego szerokość,
 * a kamera, przyciski mapy i podpis OSM liczą się od tej wolnej części. Nad arkuszem pas wysokości nagłówka ma jego
 * tło i dolną linię, więc nagłówek ciągnie się do prawej krawędzi.
 *
 * Wymagania: NFR-22, NFR-53
 *
 * @param side arkusze z boku mapy; `null`, gdy arkusze stoją od dołu i rysuje je sama mapa
 * @param top dół nagłówka nad mapą; `null`, gdy nagłówka nie ma
 * @param onMapSize wymiary samej mapy, bez miejsca arkuszy z boku
 * @param modifier wymiary mapy z miejscem arkuszy
 * @param map mapa z nakładką
 */
@Composable
internal fun MapBesideSheet(
    side: (@Composable BoxScope.() -> Unit)?,
    top: Dp?,
    onMapSize: (IntSize) -> Unit,
    modifier: Modifier = Modifier,
    map: @Composable BoxScope.() -> Unit,
) {
    Row(modifier) {
        Box(Modifier.weight(1f).fillMaxHeight().onSizeChanged(onMapSize), content = map)
        if (side != null) {
            val scheme = MaterialTheme.colorScheme
            val band = Modifier.headerBand(height = top ?: 0.dp, band = scheme.surface, line = scheme.outlineVariant)
            Box(
                modifier = Modifier.fillMaxHeight().then(band).padding(top = top ?: 0.dp),
                content = side,
            )
        }
    }
}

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
