/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Wysokosci
import io.github.dostepnykampus.core.designsystem.search.SearchFieldLook
import io.github.dostepnykampus.core.map.overlay.mapControlBorder

@Composable
@ReadOnlyComposable
private fun fieldBorder(): BorderStroke = BorderStroke(SearchFieldLook.borderWidth, SearchFieldLook.outline)

/**
 * Przycisk kontrolki mapy otwierający panel: pigułka o wysokości celu dotyku, wypełniona, gdy panel jest
 * otwarty ([isOpen]), z cieniem i obwódką kontrolki; [content] w wierszu z odstępami.
 *
 * @param isOpen czy panel przycisku jest otwarty
 * @param modifier zachowanie i opis przycisku
 * @param rowModifier wcięcia i semantyka wiersza treści
 * @param isRaised czy pigułka stoi nad mapą z cieniem; bez tego jest obrysowana jak pole nagłówka, bez cienia
 * @param content ikona i napis przycisku
 */
@Composable
internal fun MapTogglePill(
    isOpen: Boolean,
    modifier: Modifier = Modifier,
    rowModifier: Modifier = Modifier,
    isRaised: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.heightIn(min = CeleDotyku.minimum).then(modifier),
        shape = CircleShape,
        color = if (isOpen) scheme.primaryContainer else scheme.surfaceContainerLowest,
        shadowElevation = if (isRaised) Wysokosci.kontrolkiMapy else 0.dp,
        border = if (isRaised) mapControlBorder() else fieldBorder(),
    ) {
        Row(
            modifier = Modifier.heightIn(min = CeleDotyku.minimum).then(rowModifier),
            horizontalArrangement = Arrangement.spacedBy(Odstepy.xs),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
