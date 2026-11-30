/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

private const val SENTENCE_ENDS = ".!?"

/**
 * Tekst z danych jako zdanie w arkuszu: od wielkiej litery i z kropką na końcu, gdy nie kończy się już znakiem końca
 * zdania, np. „na ścieżkę wystaje krzak” → „Na ścieżkę wystaje krzak.”. Tekst nie może być pusty.
 *
 * Wymagania: US1.4, US2.6, US3.3
 */
internal fun String.asSentence(): String {
    val capital = replaceFirstChar(Char::titlecaseChar)
    return if (capital.last() in SENTENCE_ENDS) capital else "$capital."
}
