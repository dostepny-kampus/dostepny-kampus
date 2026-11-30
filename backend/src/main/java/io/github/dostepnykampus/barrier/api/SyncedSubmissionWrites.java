/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.api;

import java.util.UUID;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/**
 * Zapis treści zgłoszenia według schematów NewSubmission i SubmissionUpdate.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface SyncedSubmissionWrites {

    /**
     * Zapisuje nowe zgłoszenie lub edycję aktualnej wersji.
     *
     * @param id Identyfikator edytowanego zgłoszenia albo null przy utworzeniu
     * @param body Treść operacji w JSON
     * @param actor Konto i role z uwierzytelnionego żądania
     * @return Zapisane zgłoszenie w JSON według schematu Submission
     */
    String write(@Nullable UUID id, String body, Actor actor);

    /**
     * Tożsamość i role składającego operację.
     *
     * @param name Identyfikator konta
     * @param role Sprawdza role konta
     * @since 0.1.0
     */
    record Actor(String name, Predicate<String> role) {
    }
}
