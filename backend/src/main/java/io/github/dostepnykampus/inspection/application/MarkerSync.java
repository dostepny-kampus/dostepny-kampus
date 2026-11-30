/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.application;

import io.github.dostepnykampus.inspection.api.MarkerWrites;
import io.github.dostepnykampus.inspection.api.PlacedMarker;
import io.github.dostepnykampus.inspection.domain.MarkerPlace;
import io.github.dostepnykampus.inspection.domain.NewMarker;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Zapis i cofanie znaczników z paczki zmian przez {@link MarkerService}.
 *
 * <p>Wymagania: US15.1, US15.2, BR-20</p>
 *
 * @since 0.1.0
 */
@Component
public final class MarkerSync implements MarkerWrites {

    /** Zapis znaczników w transakcji. */
    private final MarkerService service;

    MarkerSync(final MarkerService service) {
        this.service = service;
    }

    @Override
    public Set<UUID> place(final List<PlacedMarker> markers) {
        return this.service.place(markers.stream().map(MarkerSync::toMarker).toList());
    }

    @Override
    public Set<UUID> revoke(final List<UUID> ids, final String author) {
        return this.service.revoke(ids, author);
    }

    private static NewMarker toMarker(final PlacedMarker placed) {
        final String floor = placed.floor();
        MarkerPlace place = new MarkerPlace.Building(placed.building());
        if (floor != null) {
            place = new MarkerPlace.Floor(placed.building(), floor);
        }
        return new NewMarker(placed.id(), place, placed.author());
    }
}
