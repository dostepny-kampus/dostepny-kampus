/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.api;

import java.util.UUID;
import java.util.function.Predicate;
import tools.jackson.databind.JsonNode;

/**
 * Zapis treści zgłoszenia według schematów NewSubmission i SubmissionUpdate.
 *
 * @since 0.1.0
 */
public interface SyncedSubmissionWrites {

    /**
     * Przyjmuje nowe zgłoszenie.
     *
     * @param body Treść nowego zgłoszenia
     * @param author Identyfikator zalogowanego konta
     * @param role Sprawdza role konta
     * @return Zapisane zgłoszenie według schematu Submission
     */
    JsonNode create(JsonNode body, String author, Predicate<String> role);

    /**
     * Zapisuje edycję aktualnej wersji.
     *
     * @param id Identyfikator zgłoszenia
     * @param body Treść edycji z wersją bazową
     * @param author Identyfikator zalogowanego konta
     * @param role Sprawdza role konta
     * @return Zapisane zgłoszenie według schematu Submission
     */
    JsonNode update(UUID id, JsonNode body, String author, Predicate<String> role);
}
