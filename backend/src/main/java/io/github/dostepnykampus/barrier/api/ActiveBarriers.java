/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Odczyt zaakceptowanych, aktywnych barier dla innych modułów serwera.
 *
 * <p>Wymagania: BR-25, US8</p>
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface ActiveBarriers {

    /**
     * Zwraca zaakceptowane, nieusunięte bariery przypisane do budynku.
     *
     * @param symbol Symbol budynku, np. {@code C-13}
     * @return Lista aktywnych barier budynku (bez oznaczeń wejść)
     */
    List<Barrier> byBuilding(String symbol);

    /**
     * Aktywna bariera budynku bez wartości pustych (brak pola to pusty napis albo zero).
     *
     * @param id Identyfikator zgłoszenia
     * @param entrance Identyfikator wejścia albo pusty napis
     * @param floor Etykieta albo numer piętra albo pusty napis
     * @param group Nazwa grupy bariery albo pusty napis
     * @param type Kod typu bariery albo pusty napis
     * @param severity Uciążliwość 1–3 albo 0, gdy nieznana
     * @param description Opis bariery albo pusty napis
     * @param verified Chwila przyjęcia albo {@link Instant#MIN}
     * @since 0.1.0
     */
    record Barrier(
        UUID id,
        String entrance,
        String floor,
        String group,
        String type,
        int severity,
        String description,
        Instant verified
    ) {
    }
}
