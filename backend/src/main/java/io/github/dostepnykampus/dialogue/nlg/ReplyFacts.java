/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlg;

/**
 * Opcjonalne fakty domenowe przekazywane generatorowi odpowiedzi z odczytu budynków i barier.
 *
 * <p>Wymagania: US4.2, NFR-42</p>
 *
 * @param building Symbol budynku kampusu albo pusty napis
 * @param detail Gotowe zwięzłe zdanie z danymi z bazy albo pusty napis
 * @since 0.1.0
 */
public record ReplyFacts(String building, String detail) {

    /** Brak dodatkowych faktów domenowych dla bieżącej tury. */
    public static final ReplyFacts EMPTY = new ReplyFacts("", "");
}
