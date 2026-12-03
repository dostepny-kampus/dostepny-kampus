/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.annotation.StringRes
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
                    AttributionLink(R.string.mapa_openmaptiles_podpis, R.string.mapa_openmaptiles_otworz, style) {
                        uriHandler.openUri(OPENMAPTILES_SITE)
                    }
                },
                { Text(text = SEPARATOR, modifier = Modifier.semantics { hideFromAccessibility() }, style = style) },
                {
                    AttributionLink(R.string.mapa_osm_podpis, R.string.mapa_osm_otworz_prawa, style) {
                        uriHandler.openUri(OSM_COPYRIGHT)
                    }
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
private fun AttributionLink(@StringRes name: Int, @StringRes action: Int, style: TextStyle, onOpen: () -> Unit) {
    val label = stringResource(action)
    Box(
        modifier =
            Modifier
                .clickable(onClickLabel = label, role = Role.Button, onClick = onOpen)
                .heightIn(min = CeleDotyku.minimum),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(name),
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
    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val dot = measurables[DOT].single().measure(loose)
        val first = TextBox(measurables[FIRST].single().measure(loose), dot)
        val second = TextBox(measurables[SECOND].single().measure(loose), dot)
        val plate = measurables[PLATE].single()
        val isOneLine = first.box.width + dot.width + second.box.width <= constraints.maxWidth
        return if (isOneLine) oneLine(plate, first, dot, second) else twoLines(plate, first, second)
    }

    private fun MeasureScope.oneLine(
        plate: Measurable,
        first: TextBox,
        dot: Placeable,
        second: TextBox,
    ): MeasureResult {
        val width = first.box.width + dot.width + second.box.width
        val height = maxOf(first.box.height, second.box.height)
        val firstY = (height - first.box.height) / 2
        val secondY = (height - second.box.height) / 2
        val top = minOf(firstY + first.top, secondY + second.top)
        val bottom = maxOf(firstY + first.bottom, secondY + second.bottom)
        val back = plate.measure(Constraints.fixed(width, bottom - top))
        return layout(width, height) {
            back.place(0, top)
            first.box.place(0, firstY)
            dot.place(first.box.width, firstY + first.top)
            second.box.place(first.box.width + dot.width, secondY)
        }
    }

    private fun MeasureScope.twoLines(plate: Measurable, first: TextBox, second: TextBox): MeasureResult {
        val width = maxOf(first.box.width, second.box.width)
        val secondY = first.bottom - second.top
        val back = plate.measure(Constraints.fixed(width, secondY + second.bottom - first.top))
        return layout(width, maxOf(first.box.height, secondY + second.box.height)) {
            back.place(0, first.top)
            first.box.place(0, 0)
            second.box.place(0, secondY)
        }
    }

    private const val PLATE = 0
    private const val FIRST = 1
    private const val DOT = 2
    private const val SECOND = 3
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
