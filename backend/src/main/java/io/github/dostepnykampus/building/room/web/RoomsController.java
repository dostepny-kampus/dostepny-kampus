/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.web;

import io.github.dostepnykampus.building.room.application.RoomReading;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operacja searchRooms (sala po numerze). Pomieszczenia pięter daje plan budynku getBuildingPlan.
 *
 * <p>Wymagania: US18.1, NFR-40</p>
 *
 * @since 0.1.0
 */
@RestController
public final class RoomsController {

    /**
     * Sale zapisanych planów pięter.
     */
    private final RoomReading rooms;

    RoomsController(final RoomReading rooms) {
        this.rooms = rooms;
    }

    /**
     * Szuka sali po numerze, opcjonalnie w budynku podanym przed numerem.
     *
     * @param text Parametr {@code q}, np. {@code A-1 329}
     * @return Znalezione sale; pusta lista, gdy nic nie pasuje
     */
    @GetMapping("/rooms")
    RoomSearchResponse searchRooms(@RequestParam("q") final String text) {
        final RoomQuery query = new RoomQuery(text);
        final String number = query.number();
        return new RoomSearchResponse(
            query.building()
                .map(symbol -> this.rooms.search(number, symbol))
                .orElseGet(() -> this.rooms.search(number))
        );
    }
}
