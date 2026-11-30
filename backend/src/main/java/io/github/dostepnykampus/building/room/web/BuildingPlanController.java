/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.web;

import io.github.dostepnykampus.building.application.BuildingReading;
import io.github.dostepnykampus.building.domain.FloorList;
import io.github.dostepnykampus.building.room.application.RoomReading;
import io.github.dostepnykampus.shared.error.MissingResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operacja getBuildingPlan: wszystkie piętra budynku z pomieszczeniami w jednej odpowiedzi.
 *
 * <p>Wymagania: US16.1, BR-G3, NFR-48</p>
 *
 * @since 0.1.0
 */
@RestController
public final class BuildingPlanController {

    /**
     * Piętra budynków.
     */
    private final BuildingReading buildings;

    /**
     * Pomieszczenia zapisanych planów pięter.
     */
    private final RoomReading rooms;

    BuildingPlanController(final BuildingReading buildings, final RoomReading rooms) {
        this.buildings = buildings;
        this.rooms = rooms;
    }

    /**
     * Zwraca plan budynku; nieznany budynek daje 404, budynek podstawowy pustą listę pięter.
     * Piętro usunięte w trakcie odczytu nie trafia do odpowiedzi.
     *
     * @param symbol Symbol budynku
     * @return Piętra budynku od najniższego z obrysem, pomieszczeniami i źródłem danych
     */
    @GetMapping("/buildings/{symbol}/plan")
    BuildingPlanResponse getBuildingPlan(@PathVariable("symbol") final String symbol) {
        final FloorList list = this.buildings.floors(symbol).orElseThrow(
            () -> new MissingResource("Nie ma budynku %s".formatted(symbol))
        );
        return new BuildingPlanResponse(
            list.source(),
            list.floors().stream().flatMap(
                floor -> this.rooms.rooms(symbol, floor.id())
                    .map(found -> new BuildingPlanResponse.Level(floor, found)).stream()
            ).toList()
        );
    }
}
