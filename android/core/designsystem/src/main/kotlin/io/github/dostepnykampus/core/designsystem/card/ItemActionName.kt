/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.R

/**
 * Nazwa dla TalkBack czynności powtarzanej w każdej pozycji listy: widoczny napis [action], dwukropek i nazwa
 * pozycji [item], np. „Otwórz: Wąskie drzwi”. Zaczyna się od widocznych słów, więc sterowanie głosem działa dalej.
 *
 * Wymagania: NFR-18
 */
@Composable
@ReadOnlyComposable
public fun itemActionName(action: String, item: String): String =
    stringResource(R.string.czynnosc_pozycji, action, item)

/**
 * Nazwa [name] czytana przez TalkBack zamiast napisu przycisku; napis na ekranie się nie zmienia.
 *
 * Wymagania: NFR-18
 */
public fun Modifier.spokenName(name: String): Modifier = semantics { contentDescription = name }
