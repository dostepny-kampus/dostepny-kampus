/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.text

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration
import io.github.dostepnykampus.core.designsystem.Typografia

/**
 * Wygląd odnośnika w tekście (`LinkAnnotation`): kolor `primary` i podkreślenie, więc odnośnik nie różni się od tekstu
 * samym kolorem. Odnośnik [isStandalone] stoi sam w wierszu po etykiecie, np. „Kontakt z zespołem:”, i ma też grubość
 * [Typografia.wyroznienieWaga]; odnośnik w zdaniu, np. nazwa źródła mapy, ma grubość tekstu.
 *
 * Wymagania: NFR-15, NFR-18
 */
@Composable
@ReadOnlyComposable
public fun linkStyles(isStandalone: Boolean = false): TextLinkStyles =
    TextLinkStyles(
        SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            fontWeight = if (isStandalone) Typografia.wyroznienieWaga else null,
            textDecoration = TextDecoration.Underline,
        ),
    )
