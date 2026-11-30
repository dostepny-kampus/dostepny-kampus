/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Tekst z danych jako zdanie w arkuszu. Wymagania: US1.4, US2.6, US3.3 */
class SentenceTest {
    /** Wiersz: tekst małą literą bez kropki → wielka litera i kropka; tekst z końcem zdania zostaje bez kropki. */
    @Test
    fun capitalizesAndEndsSentence() {
        val texts = listOf("na ścieżkę wystaje krzak", "Uwaga!", "Czy wejście jest otwarte?")
        val sentences = texts.map { it.asSentence() }
        val expected = listOf("Na ścieżkę wystaje krzak.", "Uwaga!", "Czy wejście jest otwarte?")
        assertEquals(expected, sentences, "zdania z tekstu danych")
    }
}
