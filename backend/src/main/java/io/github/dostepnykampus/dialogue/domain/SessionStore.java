/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.domain;

import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Port domenowy magazynu sesji dialogu z atomową aktualizacją, historią rozmowy
 * i kontrolą właściciela (ochrona IDOR).
 *
 * <p>Wymagania: US4.2, NFR-23, NFR-27, NFR-29, NFR-57</p>
 *
 * @since 0.1.0
 */
public interface SessionStore {

    /**
     * Odczytuje sesję, o ile istnieje i należy do podanego właściciela.
     *
     * @param id Identyfikator sesji
     * @param owner Identyfikator konta albo pusty napis dla gościa
     * @return Sesja albo pusty wynik, gdy wygasła lub należy do innego konta
     */
    Optional<DialogSession> find(UUID id, String owner);

    /**
     * Odczytuje bieżącą aktywną sesję zalogowanego właściciela (współdzieloną między urządzeniami).
     *
     * @param owner Identyfikator zalogowanego konta albo pusty napis dla gościa
     * @return Aktywna sesja albo pusty wynik dla gościa lub po resecie
     */
    Optional<DialogSession> current(String owner);

    /**
     * Atomowo aktualizuje istniejącą sesję albo otwiera nową pod świeżym stanem początkowym,
     * gdy sesja wygasła lub nie należy do podanego właściciela.
     *
     * @param id Identyfikator sesji
     * @param owner Identyfikator konta albo pusty napis dla gościa
     * @param step Funkcja wyznaczająca nowy stan sesji
     * @return Utrwalona sesja po kroku dialogu
     */
    DialogSession update(UUID id, String owner, UnaryOperator<DialogSession> step);

    /**
     * Czyści bieżącą aktywną sesję i historię rozmowy podanego właściciela („Nowa rozmowa”).
     *
     * @param owner Identyfikator zalogowanego konta albo pusty napis dla gościa
     */
    void reset(String owner);
}
