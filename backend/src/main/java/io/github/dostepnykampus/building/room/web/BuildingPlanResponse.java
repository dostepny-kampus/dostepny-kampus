/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.web;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.github.dostepnykampus.building.domain.Floor;
import io.github.dostepnykampus.building.room.RoomList;
import java.util.List;

/**
 * Plan budynku w odpowiedzi HTTP, zgodny ze schematem BuildingPlan.
 *
 * <p>Wymagania: US16.1, NFR-40</p>
 *
 * @param source Nazwa źródła danych planów pięter
 * @param floors Piętra od najniższego z obrysem i pomieszczeniami
 * @since 0.1.0
 */
public record BuildingPlanResponse(String source, List<Level> floors) {

    /**
     * Piętro w odpowiedzi HTTP, zgodne ze schematem FloorPlan.
     *
     * @param id Identyfikator piętra
     * @param label Etykieta piętra
     * @param order Kolejność piętra w budynku
     * @param floorOutline Obrys piętra jako GeoJSON
     * @param rooms Pomieszczenia piętra
     * @since 0.1.0
     */
    public record Level(
        String id, String label, int order, @JsonRawValue String floorOutline,
        List<RoomListResponse.Room> rooms
    ) {

        /**
         * Odpowiedź z piętra i jego pomieszczeń.
         *
         * @param floor Piętro z listy pięter budynku
         * @param list Pomieszczenia piętra
         */
        public Level(final Floor floor, final RoomList list) {
            this(
                floor.id(), floor.label(), floor.order(), list.outline(),
                list.rooms().stream().map(RoomListResponse.Room::new).toList()
            );
        }
    }
}
