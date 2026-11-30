/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.text

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * Tytuł pozycji, mniejszy od [SectionTitle]: tytuł karty pozycji listy albo budynku nad jego listą. Tekst [text] ma
 * styl `titleMedium`, a TalkBack zna go jako nagłówek, więc gest nagłówków przechodzi od pozycji do pozycji.
 * W karcie, która łączy treść w jeden węzeł, nagłówkiem staje się cała karta.
 *
 * Wymagania: NFR-18
 */
@Composable
public fun ItemTitle(text: String, modifier: Modifier = Modifier) {
    Text(text = text, modifier = modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}
