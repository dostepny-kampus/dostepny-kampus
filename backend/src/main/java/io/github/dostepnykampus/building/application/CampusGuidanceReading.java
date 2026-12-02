/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.application;

import io.github.dostepnykampus.building.api.CampusGuidance;
import io.github.dostepnykampus.building.domain.Building;
import io.github.dostepnykampus.building.domain.Buildings;
import io.github.dostepnykampus.building.domain.RecommendedEntrance;
import io.github.dostepnykampus.building.room.RoomFacilities;
import io.github.dostepnykampus.building.room.RoomSearch;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Odczyt danych potrzebnych do wskazania budynku, wejścia albo sali.
 *
 * <p>Wymagania: BR-25, US18.1</p>
 *
 * @since 0.1.0
 */
@Service
public final class CampusGuidanceReading implements CampusGuidance {

    /** Port odczytu budynków. */
    private final Buildings buildings;

    /** Port wyszukiwania sal. */
    private final RoomSearch search;

    /** Port odczytu wyposażenia z planów. */
    private final RoomFacilities plans;

    /**
     * Tworzy odczyt danych dostępności.
     *
     * @param buildings Port odczytu budynków
     * @param search Port wyszukiwania sal
     * @param plans Port odczytu wyposażenia z planów
     */
    public CampusGuidanceReading(
        final Buildings buildings, final RoomSearch search, final RoomFacilities plans
    ) {
        this.buildings = buildings;
        this.search = search;
        this.plans = plans;
    }

    @Override
    public Set<String> symbols() {
        return this.buildings.listBuildings().buildings().stream()
            .map(Building::symbol)
            .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Optional<BuildingSummary> building(final String symbol) {
        return this.buildings.building(symbol).map(
            card -> new BuildingSummary(
                card.symbol(), Objects.requireNonNullElse(card.name(), card.symbol())
            )
        );
    }

    @Override
    public Optional<EntranceView> entrance(
        final String symbol, final Map<String, Integer> severities
    ) {
        return this.buildings.building(symbol).flatMap(
            card -> new RecommendedEntrance(severities).select(card.entrances())
        ).map(
            entrance -> new EntranceView(
                entrance.id(), Objects.requireNonNullElse(entrance.name().text(), "Wejście")
            )
        );
    }

    @Override
    public List<RoomMatch> rooms(final String symbol, final String number) {
        return this.search.rooms(number, symbol).stream().map(
            hit -> new RoomMatch(
                hit.room().id(), Objects.requireNonNull(hit.room().number()),
                hit.floor().id(), hit.floor().label()
            )
        ).toList();
    }

    @Override
    public List<Facility> facilities(final String symbol) {
        return this.plans.facilities(symbol);
    }
}
