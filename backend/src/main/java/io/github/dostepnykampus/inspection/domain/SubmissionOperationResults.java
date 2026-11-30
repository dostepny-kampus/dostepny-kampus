/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.domain;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Pierwszy wynik operacji zgłoszenia dla pary konto i identyfikator.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface SubmissionOperationResults {

    /**
     * Zwraca zapisany wynik lub wykonuje operację i zapisuje wynik w transakcji wywołującego.
     *
     * @param author Identyfikator konta
     * @param id Identyfikator operacji
     * @param write Zapis zgłoszenia zwracający wynik w JSON
     * @return Pierwszy wynik w JSON
     */
    String first(String author, UUID id, Supplier<String> write);
}
