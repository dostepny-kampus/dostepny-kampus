/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.card.NavigationRow
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import io.github.dostepnykampus.core.map.overlay.MapControlIcons
import io.github.dostepnykampus.feature.map.R

/**
 * Wiersz budynku [symbol] pod nagłówkiem arkusza, który przez [onClick] otwiera kartę tego budynku; cały wiersz to
 * jeden cel dotyku z nazwą i czynnością dla TalkBack. Nazwa [name] z danych stoi pod napisem i dochodzi do opisu
 * dla TalkBack; [contentPadding] to odstęp wewnątrz celu dotyku.
 *
 * Wymagania: US2.8, NFR-17, NFR-18, NFR-20
 */
@Composable
internal fun BuildingLink(
    symbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    name: String? = null,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val text = stringResource(R.string.mapa_budynek, symbol)
    val action = stringResource(R.string.mapa_otwiera_opis_budynku)
    val isLarge = currentLayoutFit().isLargeText
    val linkSemantics =
        Modifier.clearAndSetSemantics {
            contentDescription = listOfNotNull(text, name).joinToString(separator = ", ")
            role = Role.Button
            onClick(label = action) {
                onClick()
                true
            }
        }
    NavigationRow(
        onClick = onClick,
        modifier = modifier.then(linkSemantics),
        leadingIcon = if (isLarge) null else MapControlIcons.Building,
        iconTint = MaterialTheme.colorScheme.primary,
        onClickLabel = action,
        contentPadding = contentPadding,
    ) {
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = Typografia.wyroznienieWaga,
            )
            name?.let { shown ->
                Text(
                    text = shown,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
