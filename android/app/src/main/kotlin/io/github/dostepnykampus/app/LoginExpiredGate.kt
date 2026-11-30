/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.card.TextAction
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit

/**
 * Pasek „Logowanie wygasło.” nad aplikacją po odmowie 401 albo gdy kolejka czeka na ponowne zalogowanie. Gdy
 * [isExpired], nad [content] stoi pasek z tłem `errorContainer` i przyciskiem tekstowym „Zaloguj się”
 * ([onSignIn]). Napis i przycisk stoją w jednym wierszu, a przy dużej czcionce ([currentLayoutFit]) przycisk
 * stoi pod napisem.
 * TalkBack ogłasza napis raz, gdy pasek się pojawia.
 *
 * Wymagania: BR-26, US9.4, US14.4, NFR-18, NFR-52
 *
 * @param isExpired czy pokazać pasek
 * @param onSignIn „Zaloguj się”: L1
 * @param modifier wymiary nadane przez oboczkę
 * @param content aplikacja pod paskiem
 */
@Composable
fun LoginExpiredGate(
    isExpired: Boolean,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Column(modifier = modifier) {
        if (isExpired) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                val inner = Modifier.windowInsetsPadding(top).padding(horizontal = Odstepy.m, vertical = Odstepy.xs)
                if (currentLayoutFit().isLargeText) {
                    Column(modifier = inner) { BannerParts(onSignIn) }
                } else {
                    FlowRow(
                        modifier = inner,
                        horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) { BannerParts(onSignIn) }
                }
            }
        }
        val below = if (isExpired) Modifier.consumeWindowInsets(top) else Modifier
        Box(modifier = Modifier.weight(1f).then(below)) { content() }
    }
}

@Composable
private fun BannerParts(onSignIn: () -> Unit) {
    Text(
        text = stringResource(R.string.logowanie_wygaslo),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    TextAction(onClick = onSignIn) { Text(stringResource(R.string.logowanie_zaloguj)) }
}
