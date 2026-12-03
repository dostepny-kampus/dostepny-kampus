/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.Wysokosci
import io.github.dostepnykampus.core.map.R

/** Strona praw autorskich OpenStreetMap, cel odnośnika w podpisie mapy i w panelu „Źródła danych”. Wymagania: NFR-37 */
public const val OSM_COPYRIGHT: String = "https://www.openstreetmap.org/copyright"

/**
 * Podpis „© OpenStreetMap” na mapie: dotknięcie otwiera stronę praw autorskich OpenStreetMap, a cel dotyku ma
 * co najmniej 48 dp.
 *
 * Wymagania: NFR-37, NFR-53
 *
 * @param modifier położenie podpisu na mapie
 */
@Composable
public fun OsmAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val openCopyright = stringResource(R.string.mapa_osm_otworz_prawa)
    Box(
        modifier =
            modifier
                .padding(horizontal = Odstepy.s)
                .clickable(onClickLabel = openCopyright, role = Role.Button) { uriHandler.openUri(OSM_COPYRIGHT) }
                .heightIn(min = CeleDotyku.minimum),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shadowElevation = Wysokosci.kontrolkiMapy,
            border = mapControlBorder(),
        ) {
            Text(
                text = stringResource(R.string.mapa_osm_podpis),
                modifier = Modifier.padding(horizontal = Odstepy.s),
                textDecoration = TextDecoration.Underline,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontSize = Typografia.podpisOsm,
                        lineHeight = TextUnit.Unspecified,
                    ),
            )
        }
    }
}
