/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.Obramowania

/**
 * Powierzchnia karty, ramki grupy i panelu na całą szerokość: tło `surfaceContainerLowest`, kształt
 * `shapes.large`; przy [isFramed] ramka [Obramowania.ramka] w kolorze `outline`, która oddziela sąsiednie pozycje.
 * Wcięcie treści [content] nadaje wołający.
 *
 * Wymagania: NFR-16, NFR-21
 */
@Composable
internal fun CardSurface(isFramed: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = if (isFramed) BorderStroke(Obramowania.ramka, MaterialTheme.colorScheme.outline) else null,
        content = content,
    )
}
