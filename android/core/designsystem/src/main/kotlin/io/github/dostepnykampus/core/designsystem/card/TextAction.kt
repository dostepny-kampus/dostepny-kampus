/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.focus.focusRing

/**
 * Przycisk tekstowy z treścią [content] w wierszu i celem dotyku co najmniej [CeleDotyku.minimum]; rośnie z tekstem.
 * Przy [enabled] fałszywym przycisk nie reaguje.
 *
 * Wymagania: NFR-17, NFR-20
 */
@Composable
public fun TextAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = ButtonDefaults.textShape
    TextButton(
        onClick = onClick,
        modifier = modifier.focusRing(MaterialTheme.colorScheme.primary, shape).heightIn(min = CeleDotyku.minimum),
        enabled = enabled,
        shape = shape,
        content = content,
    )
}
