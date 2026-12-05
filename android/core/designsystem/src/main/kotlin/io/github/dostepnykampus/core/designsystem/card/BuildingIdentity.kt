/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.R
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.Zaokraglenia
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit

/**
 * Układ budynku z karty V1: znak budynku [symbol] na plakietce i obok [content], a przy dużej czcionce znak nad
 * [content] na całą szerokość. Ten sam układ ma budynek na V1, K1 i C1.
 *
 * Wymagania: NFR-17, NFR-18, NFR-21
 *
 * @param symbol symbol budynku, np. „C-3”
 * @param modifier wcięcie i wymiary nadane przez kartę
 * @param content nazwa budynku z [BuildingNameLines] i wiersze ekranu pod nią
 */
@Composable
public fun SymbolLayout(symbol: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    if (currentLayoutFit().isLargeText) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
            SymbolBadge(symbol)
            content()
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(Odstepy.m),
            verticalAlignment = Alignment.Top,
        ) {
            SymbolBadge(symbol)
            Column(content = content)
        }
    }
}

/**
 * Nazwa budynku jak na karcie V1: nazwa z danych wyróżniona, pod nią „Budynek C-3”; przy dużej czcionce
 * bez tego wiersza, bo symbol stoi na plakietce. Budynek bez nazwy pokazuje sam wyróżniony wiersz „Budynek C-3”.
 *
 * Wymagania: NFR-18, NFR-19
 *
 * @param symbol symbol budynku
 * @param name nazwa z danych; `null`, gdy budynek jej nie ma
 * @param modifier wymiary nadane przez kartę
 * @param isHeading nazwa jest nagłówkiem dla TalkBack, gdy karta nie łączy treści w jeden przycisk
 */
@Composable
public fun BuildingNameLines(
    symbol: String,
    name: String?,
    modifier: Modifier = Modifier,
    isHeading: Boolean = false,
) {
    val generic = stringResource(R.string.miejsce_budynek, symbol)
    Column(modifier = modifier) {
        BuildingName(text = name ?: generic, isHeading = isHeading)
        if (name != null && !currentLayoutFit().isLargeText) {
            val color = MaterialTheme.colorScheme.onSurfaceVariant
            Text(text = generic, style = MaterialTheme.typography.bodyLarge, color = color)
        }
    }
}

@Composable
private fun BuildingName(text: String, isHeading: Boolean) {
    Text(
        text = text,
        modifier = if (isHeading) Modifier.semantics { heading() } else Modifier,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = Typografia.wyroznienieWaga,
    )
}

/**
 * Karta-przycisk z [SymbolLayout] w ramce: cała karta to jeden cel dotyku [onClick], a TalkBack czyta
 * [description] i czynność [action], gdy jest. Tak wygląda budynek na liście V1 i na liście wyboru C1.
 *
 * Wymagania: NFR-17, NFR-18, NFR-20
 *
 * @param symbol symbol na plakietce
 * @param description tekst czytany przez TalkBack zamiast treści karty
 * @param action nazwa czynności dla TalkBack; `null` zostawia domyślną
 * @param onClick wybór karty
 * @param modifier wymiary nadane przez listę
 * @param content treść obok znaku
 */
@Composable
public fun SymbolCard(
    symbol: String,
    description: String,
    action: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Zaokraglenia.duze)
    val choiceSemantics =
        Modifier.clearAndSetSemantics {
            contentDescription = description
            role = Role.Button
            onClick(label = action) {
                onClick()
                true
            }
        }
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .focusRing(MaterialTheme.colorScheme.primary, shape)
                .clip(shape)
                .then(choiceSemantics)
                .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(Obramowania.ramka, MaterialTheme.colorScheme.outlineVariant),
    ) {
        SymbolLayout(
            symbol = symbol,
            modifier = Modifier.heightIn(min = CeleDotyku.minimum).padding(Odstepy.m),
            content = content,
        )
    }
}

@Composable
private fun SymbolBadge(symbol: String) {
    Surface(shape = RoundedCornerShape(Zaokraglenia.srednie), color = MaterialTheme.colorScheme.primaryContainer) {
        Box(
            modifier = Modifier.defaultMinSize(minWidth = CeleDotyku.przycisk, minHeight = CeleDotyku.minimum),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = symbol,
                modifier = Modifier.padding(horizontal = Odstepy.s),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = Typografia.wyroznienieWaga,
            )
        }
    }
}
