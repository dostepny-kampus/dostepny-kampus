/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.api;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Zapis i cofanie znaczników pięter z paczki zmian telefonu.
 *
 * <p>Wymagania: US15.1, US15.2, BR-20</p>
 *
 * @since 0.1.0
 */
public interface MarkerWrites {

    /**
     * Zapisuje znaczniki w jednej transakcji, raz na identyfikator; błąd zapisu któregokolwiek
     * wycofuje wszystkie.
     *
     * @param markers Znaczniki w kolejności zapisu w telefonie
     * @return Identyfikatory znaczników pominiętych z powodu nieznanego budynku albo piętra
     */
    Set<UUID> place(List<PlacedMarker> markers);

    /**
     * Cofa znaczniki w jednej transakcji; cudzy albo nieistniejący znacznik zostaje bez zmian,
     * a cofnięcie już cofniętego jest udane.
     *
     * @param ids Identyfikatory cofanych znaczników w kolejności zapisu w telefonie
     * @param author Identyfikator konta z tokenu
     * @return Identyfikatory znaczników, których konto nie ma
     */
    Set<UUID> revoke(List<UUID> ids, String author);
}
