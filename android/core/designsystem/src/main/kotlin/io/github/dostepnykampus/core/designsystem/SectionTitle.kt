/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * Tytuł sekcji ekranu: tekst [text] stylem `titleLarge`, który TalkBack zna jako nagłówek, więc osoba przechodzi
 * między sekcjami gestem nagłówków. Odstęp wokół tytułu wyznacza wołający przez [modifier].
 *
 * Wymagania: NFR-15, NFR-18
 */
@Composable
public fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text = text, modifier = modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}
