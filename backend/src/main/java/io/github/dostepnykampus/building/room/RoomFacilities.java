/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room;

import io.github.dostepnykampus.building.api.CampusGuidance;
import java.util.List;

/**
 * Odczyt wind i toalet z planów budynku.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface RoomFacilities {

    /**
     * Odczytuje wyposażenie planu od najniższego piętra.
     *
     * @param symbol Symbol budynku
     * @return Wpisy wyposażenia z planów
     */
    List<CampusGuidance.Facility> facilities(String symbol);
}
