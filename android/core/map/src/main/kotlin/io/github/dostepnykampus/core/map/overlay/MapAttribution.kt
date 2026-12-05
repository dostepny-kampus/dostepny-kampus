/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.Wysokosci
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.map.R

/** Strona praw autorskich OpenStreetMap, cel odnośnika w podpisie mapy i w panelu „Źródła danych”. Wymagania: NFR-37 */
public const val OSM_COPYRIGHT: String = "https://www.openstreetmap.org/copyright"

/** Strona schematu i licencji OpenMapTiles, cel odnośnika w podpisie mapy i w „Źródłach danych”. Wymagania: NFR-37 */
public const val OPENMAPTILES_SITE: String = "https://openmaptiles.org/"

/**
 * Podpis mapy „© OpenMapTiles · © OpenStreetMap” w jednej plakietce (ADR-0019): każda nazwa otwiera stronę licencji
 * swojego źródła i ma cel dotyku co najmniej 48 dp. Gdy oba odnośniki nie mieszczą się w jednym wierszu, plakietka
 * łamie się na dwa wiersze bez kropki.
 *
 * Wymagania: NFR-37, NFR-53
 *
 * @param modifier położenie podpisu na mapie
 */
@Composable
public fun MapAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val style =
        MaterialTheme.typography.bodyLarge.copy(fontSize = Typografia.podpisOsm, lineHeight = TextUnit.Unspecified)
    Layout(
        contents =
            listOf(
                { AttributionPlate() },
                {
                    AttributionLink(
                        name = stringResource(R.string.mapa_openmaptiles_podpis),
                        action = stringResource(R.string.mapa_openmaptiles_otworz),
                        style = style,
                        onOpen = { uriHandler.openUri(OPENMAPTILES_SITE) },
                    )
                },
                { Text(text = SEPARATOR, modifier = Modifier.semantics { hideFromAccessibility() }, style = style) },
                {
                    AttributionLink(
                        name = stringResource(R.string.mapa_osm_podpis),
                        action = stringResource(R.string.mapa_osm_otworz_prawa),
                        style = style,
                        onOpen = { uriHandler.openUri(OSM_COPYRIGHT) },
                    )
                },
            ),
        modifier = modifier.padding(horizontal = Odstepy.s),
        measurePolicy = AttributionLayout,
    )
}

@Composable
private fun AttributionPlate() {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = Wysokosci.kontrolkiMapy,
        border = mapControlBorder(),
        content = {},
    )
}

@Composable
private fun AttributionLink(name: String, action: String, style: TextStyle, onOpen: () -> Unit) {
    Box(
        modifier =
            Modifier
                .focusRing(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                .clickable(onClickLabel = action, role = Role.Button, onClick = onOpen)
                .heightIn(min = CeleDotyku.minimum),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name,
            modifier = Modifier.padding(horizontal = Odstepy.s),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textDecoration = TextDecoration.Underline,
            style = style,
        )
    }
}

/**
 * Układ podpisu: odnośniki w wierszu z kropką, a gdy się nie mieszczą, jeden pod drugim. Plakietka stoi pod nimi
 * i obejmuje tylko wiersze tekstu, także złamanego, a cele dotyku 48 dp wystają poza nią.
 */
private object AttributionLayout : MultiContentMeasurePolicy {
    private const val PLATE = 0
    private const val FIRST = 1
    private const val DOT = 2
    private const val SECOND = 3

    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val dot = measurables[DOT].single().measure(loose)
        val first = TextBox(box = measurables[FIRST].single().measure(loose), line = dot)
        val second = TextBox(box = measurables[SECOND].single().measure(loose), line = dot)
        val plate = measurables[PLATE].single()
        val isOneLine = first.box.width + dot.width + second.box.width <= constraints.maxWidth
        return if (isOneLine) {
            oneLine(plate = plate, first = first, dot = dot, second = second)
        } else {
            twoLines(plate = plate, first = first, second = second)
        }
    }

    private fun MeasureScope.oneLine(
        plate: Measurable,
        first: TextBox,
        dot: Placeable,
        second: TextBox,
    ): MeasureResult {
        val width = first.box.width + dot.width + second.box.width
        val height = maxOf(a = first.box.height, b = second.box.height)
        val firstY = (height - first.box.height) / 2
        val secondY = (height - second.box.height) / 2
        val top = minOf(a = firstY + first.top, b = secondY + second.top)
        val bottom = maxOf(a = firstY + first.bottom, b = secondY + second.bottom)
        val back = plate.measure(Constraints.fixed(width = width, height = bottom - top))
        return layout(width = width, height = height) {
            back.place(x = 0, y = top)
            first.box.place(x = 0, y = firstY)
            dot.place(x = first.box.width, y = firstY + first.top)
            second.box.place(x = first.box.width + dot.width, y = secondY)
        }
    }

    private fun MeasureScope.twoLines(plate: Measurable, first: TextBox, second: TextBox): MeasureResult {
        val width = maxOf(a = first.box.width, b = second.box.width)
        val secondY = first.bottom - second.top
        val back = plate.measure(Constraints.fixed(width = width, height = secondY + second.bottom - first.top))
        return layout(width = width, height = maxOf(a = first.box.height, b = secondY + second.box.height)) {
            back.place(x = 0, y = first.top)
            first.box.place(x = 0, y = 0)
            second.box.place(x = 0, y = secondY)
        }
    }
}

/**
 * Odnośnik [box] z górną i dolną krawędzią swojego tekstu, liczonymi z linii bazowych tekstu i wysokości jednego
 * wiersza [line].
 */
private class TextBox(val box: Placeable, line: Placeable) {
    private val ascent = line[FirstBaseline]
    val top: Int = box[FirstBaseline] - ascent
    val bottom: Int = box[LastBaseline] + line.height - ascent
}

private const val SEPARATOR = "·"
