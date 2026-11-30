/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.search

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Zaokraglenia
import io.github.dostepnykampus.core.designsystem.icon.pathIcon

/**
 * Wygląd pola wyszukiwania budynku: kształt, tło, ramka i lupa przed tekstem. Pole i każdy jego przykład biorą
 * wygląd stąd.
 *
 * Wymagania: US1.1, NFR-21
 */
public object SearchFieldLook {
    /** Kształt pola. */
    public val shape: Shape = RoundedCornerShape(Zaokraglenia.kapsula)

    /** Grubość ramki pola. */
    public val borderWidth: Dp = Obramowania.pole

    /** Lupa przed tekstem. */
    public val icon: ImageVector =
        pathIcon(
            "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16" +
                "c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 " +
                "9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z",
        )

    /** Tło pola. */
    public val container: Color
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.surfaceContainerLowest

    /** Kolor ramki pola bez fokusu. */
    public val outline: Color
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.outline
}
