/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.icon

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.Zaokraglenia
import io.github.dostepnykampus.core.designsystem.focus.focusRing

private val AssistantCircleSize = 52.dp
private val AssistantPillPadding = PaddingValues(horizontal = Odstepy.m, vertical = Odstepy.xs)

/**
 * Ikona asystenta głosowego: dymek z trzema falami głosu na siatce 24 × 24.
 *
 * Wymagania: US4.2, NFR-21
 */
public val AssistantIcon: ImageVector =
    pathIcon(
        path =
            "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z" +
                "m0 14H6l-2 2V4h16v12zM8 8h2v4H8zm3-2h2v8h-2zm3 2h2v4h-2z",
        name = "AssistantIcon",
    )

/**
 * Okrągły przycisk asystenta (52 × 52 dp) w roli `primaryContainer` z ramką w ciemnym motywie.
 *
 * Wymagania: US4.2, NFR-16, NFR-17, NFR-21
 */
@Composable
public fun AssistantIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = DostepnyKampusTheme.isDark
    Surface(
        onClick = onClick,
        modifier =
            modifier
                .size(AssistantCircleSize)
                .focusRing(scheme.primary, CircleShape)
                .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        border = if (isDark) BorderStroke(Obramowania.wypelniony, scheme.primary) else null,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = AssistantIcon, contentDescription = null)
        }
    }
}

/**
 * Pigułkowy przycisk asystenta `[ikona] [label]` w roli `primaryContainer` z ramką w ciemnym motywie.
 *
 * Wymagania: US4.2, NFR-16, NFR-17, NFR-20, NFR-21
 */
@Composable
public fun AssistantPillButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = DostepnyKampusTheme.isDark
    val shape = RoundedCornerShape(Zaokraglenia.kapsula)
    Button(
        onClick = onClick,
        modifier = modifier.focusRing(scheme.primary, shape).heightIn(min = CeleDotyku.minimum),
        shape = shape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
            ),
        border = if (isDark) BorderStroke(Obramowania.wypelniony, scheme.primary) else null,
        contentPadding = AssistantPillPadding,
    ) {
        Icon(imageVector = AssistantIcon, contentDescription = null)
        Spacer(Modifier.width(Odstepy.s))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = Typografia.wyroznienieWaga,
        )
    }
}
