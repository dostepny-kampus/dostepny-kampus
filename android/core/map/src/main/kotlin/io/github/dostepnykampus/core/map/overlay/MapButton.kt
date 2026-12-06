/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Wysokosci
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.icon.pathIcon

private val ControlCircleSize = 44.dp

/**
 * Obwódka pływającej kontrolki mapy: tylko w ciemnym motywie, gdzie cień słabo widać (tokeny wizualne,
 * `wysokosci.kontrolki_mapy`).
 */
@Composable
@ReadOnlyComposable
public fun mapControlBorder(): BorderStroke? =
    BorderStroke(Obramowania.ramka, Wysokosci.kontrolkiMapyObwodkaCiemny).takeIf { DostepnyKampusTheme.isDark }

/**
 * Okrągły przycisk mapy o nazwie z zasobu [name] dla TalkBack: cel dotyku 48 dp, a w nim koło z cieniem i ikoną
 * [icon]; wypełnione, gdy panel przycisku jest otwarty ([isActive]).
 *
 * Wymagania: NFR-17, NFR-18, NFR-53
 *
 * @param name zasób nazwy przycisku dla TalkBack
 * @param icon ikona w kole, tylko ozdoba
 * @param onClick dotknięcie przycisku
 * @param modifier położenie przycisku
 * @param isActive czy panel przycisku jest otwarty
 */
@Composable
public fun MapButton(
    name: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier.size(CeleDotyku.minimum).focusRing(scheme.primary, CircleShape).clickable(
                interactionSource = interactions,
                indication = ripple(bounded = false, radius = CeleDotyku.minimum / 2),
                onClickLabel = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(ControlCircleSize),
            shape = CircleShape,
            color = if (isActive) scheme.primaryContainer else scheme.surfaceContainerLowest,
            contentColor = scheme.onSurface,
            shadowElevation = Wysokosci.kontrolkiMapy,
            border = mapControlBorder(),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = stringResource(name))
            }
        }
    }
}

/**
 * Ikony mapy: plus, minus, znak wyboru, znak terenu, lista legendy i budynek z Material Icons,
 * siatka 24 × 24.
 */
public object MapControlIcons {
    /** Plus: „Powiększ”. */
    public val Plus: ImageVector = pathIcon("M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")

    /** Minus: „Pomniejsz”. */
    public val Minus: ImageVector = pathIcon("M19 13H5v-2h14v2z")

    /** Znak wyboru przy pokazanym terenie. */
    public val Check: ImageVector = pathIcon("M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z")

    /** Znak terenu kampusu. */
    public val Area: ImageVector =
        pathIcon(
            "M12 2C6.49 2 2 6.49 2 12s4.49 10 10 10 10-4.49 10-10S17.51 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 " +
                "8 3.59 8 8-3.59 8-8 8zm3-8c0 1.66-1.34 3-3 3s-3-1.34-3-3 1.34-3 3-3 3 1.34 3 3z",
        )

    /** Budynek w odnośniku do karty budynku. */
    public val Building: ImageVector =
        pathIcon(
            "M17 11V3H7v4H3v14h8v-4h2v4h8V11h-4zM7 19H5v-2h2v2zm0-4H5v-2h2v2zm0-4H5V9h2v2zm4 4H9v-2h2v2zm0-4H9V9h2v2z" +
                "m0-4H9V5h2v2zm4 8h-2v-2h2v2zm0-4h-2V9h2v2zm0-4h-2V5h2v2zm4 12h-2v-2h2v2zm0-4h-2v-2h2v2z",
        )

    /** Lista legendy. */
    public val Legend: ImageVector =
        pathIcon("M3 13h2v-2H3v2zm0 4h2v-2H3v2zm0-8h2V7H3v2zm4 4h14v-2H7v2zm0 4h14v-2H7v2zM7 7v2h14V7H7z")

    /** „ⓘ”: legenda i źródła mapy. */
    public val Info: ImageVector =
        pathIcon(
            "M11 7h2v2h-2zm0 4h2v6h-2zm1-9C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18" +
                "c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z",
        )
}
