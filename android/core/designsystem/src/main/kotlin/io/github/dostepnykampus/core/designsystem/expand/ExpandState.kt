/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.expand

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.R

/**
 * Stan przycisku, który rozwija treść pod sobą, jako opis stanu dla TalkBack: „rozwinięte” przy [isExpanded],
 * inaczej „zwinięte”. TalkBack czyta go po nazwie przycisku.
 *
 * Wymagania: NFR-18
 */
@Composable
@ReadOnlyComposable
public fun expandStateDescription(isExpanded: Boolean): String =
    stringResource(if (isExpanded) R.string.stan_rozwiniete else R.string.stan_zwiniete)
