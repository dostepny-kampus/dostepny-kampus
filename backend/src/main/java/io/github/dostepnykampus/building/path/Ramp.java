/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path;

/**
 * Pochylnia z mapy kampusu PWr: miejsce zmiany poziomu na ścieżce dostosowanej.
 *
 * <p>Wymagania: US1.4, NFR-40</p>
 *
 * @param id Identyfikator pochylni w warstwie PWr
 * @param point Położenie jako GeoJSON Point w WGS84
 * @since 0.1.0
 */
public record Ramp(String id, String point) {
}
