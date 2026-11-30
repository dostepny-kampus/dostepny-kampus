/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons

/**
 * Wiersz nawigacji z [content], opcjonalną ikoną [leadingIcon] i szewronem [ChevronIcons.Right] po prawej, gdy
 * [opensScreen] jest prawdą. Cały wiersz ma wysokość co najmniej [CeleDotyku.minimum]; z [onClick] jest jednym
 * celem dotyku z rolą przycisku i opcjonalną etykietą [onClickLabel], a bez [onClick] scala semantykę treści.
 * [contentPadding] leży wewnątrz celu dotyku, [horizontalSpacing] ustala odstęp między ikoną, treścią i strzałką,
 * a [iconTint] barwi obie ikony.
 *
 * Wymagania: NFR-17, NFR-18, NFR-21
 */
@Composable
public fun NavigationRow(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    iconTint: Color = LocalContentColor.current,
    opensScreen: Boolean = onClick != null,
    onClickLabel: String? = null,
    horizontalSpacing: Dp = Odstepy.s,
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable BoxScope.() -> Unit,
) {
    val touch =
        onClick?.let { click ->
            Modifier
                .focusRing(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = click)
        } ?: Modifier.semantics(mergeDescendants = true) {}
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = CeleDotyku.minimum)
                .then(modifier)
                .then(touch)
                .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingIcon?.let { icon ->
            Icon(imageVector = icon, contentDescription = null, tint = iconTint)
        }
        Box(modifier = Modifier.weight(1f), content = content)
        if (opensScreen) {
            Icon(imageVector = ChevronIcons.Right, contentDescription = null, tint = iconTint)
        }
    }
}

/**
 * Wiersz nawigacji z napisem [label] (`titleMedium`), opcjonalną ikoną [leadingIcon] i szewronem
 * [ChevronIcons.Right], gdy [opensScreen] jest prawdą. Wywołuje [onClick] z rolą przycisku i opcjonalną etykietą
 * [onClickLabel]; [iconTint] barwi obie ikony.
 *
 * Wymagania: NFR-17, NFR-18, NFR-21
 */
@Composable
public fun NavigationRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    iconTint: Color = LocalContentColor.current,
    opensScreen: Boolean = true,
    onClickLabel: String? = null,
) {
    NavigationRow(
        onClick = onClick,
        modifier = modifier,
        leadingIcon = leadingIcon,
        iconTint = iconTint,
        opensScreen = opensScreen,
        onClickLabel = onClickLabel,
        horizontalSpacing = Odstepy.m,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(vertical = Odstepy.s),
            fontWeight = Typografia.wyroznienieWaga,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
