/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.sync.application;

import io.github.dostepnykampus.inspection.api.MarkerWrites;
import io.github.dostepnykampus.inspection.api.PlacedMarker;
import io.github.dostepnykampus.sync.domain.PushedMarker;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Znaczniki z paczki zapisywane i cofane w module znaczników.
 *
 * <p>Wymagania: US15.1, US15.2, BR-20</p>
 *
 * @since 0.1.0
 */
@Component
public final class SyncMarkerOperations {

    /** Zapis znaczników w module znaczników. */
    private final MarkerWrites markers;

    SyncMarkerOperations(final MarkerWrites markers) {
        this.markers = markers;
    }

    /**
     * Zapisuje znaczniki w jednej transakcji, raz na identyfikator.
     *
     * @param pushed Znaczniki w kolejności zapisu w telefonie
     * @return Identyfikatory znaczników pominiętych z powodu nieznanego budynku albo piętra
     */
    public Set<UUID> place(final List<PushedMarker> pushed) {
        return this.markers.place(
            pushed.stream().map(SyncMarkerOperations::toPlaced).toList()
        );
    }

    /**
     * Cofa znaczniki konta w jednej transakcji.
     *
     * @param ids Identyfikatory cofanych znaczników w kolejności zapisu w telefonie
     * @param author Identyfikator konta z tokenu
     * @return Identyfikatory znaczników, których konto nie ma
     */
    public Set<UUID> revoke(final List<UUID> ids, final String author) {
        return this.markers.revoke(ids, author);
    }

    private static PlacedMarker toPlaced(final PushedMarker marker) {
        return switch (marker) {
            case PushedMarker.Building building -> new PlacedMarker(
                building.id(), building.building(), null, building.author()
            );
            case PushedMarker.Floor floor -> new PlacedMarker(
                floor.id(), floor.building(), floor.floor(), floor.author()
            );
            case null -> throw new IllegalStateException("Brak znacznika z paczki");
        };
    }
}
