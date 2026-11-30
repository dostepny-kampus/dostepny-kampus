/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path;

import org.jspecify.annotations.Nullable;

/**
 * Odcinek z mapy kampusu PWr lub wyznaczony przez serwer łącznik.
 *
 * <p>Wymagania: US1.4, BR-G6, NFR-40</p>
 *
 * @param id Identyfikator odcinka albo łącznika
 * @param line Przebieg odcinka jako GeoJSON LineString w WGS84
 * @param remarks Uwaga odcinka z danych PWr bez odstępów na końcach; null bez uwagi
 *  i przy łączniku
 * @since 0.1.0
 */
public record AccessiblePath(String id, String line, @Nullable String remarks) {

    /**
     * Odcinek bez uwagi.
     *
     * @param id Identyfikator odcinka albo łącznika
     * @param line Przebieg odcinka jako GeoJSON LineString w WGS84
     */
    public AccessiblePath(final String id, final String line) {
        this(id, line, null);
    }
}
