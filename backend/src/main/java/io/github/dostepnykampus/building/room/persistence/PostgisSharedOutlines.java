/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.persistence;

import io.github.dostepnykampus.building.room.SharedOutlines;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Podział konturu wspólnego dla budynków szczegółowych z pomieszczeniami w jednej instrukcji.
 * Wierzchołki konturów pomieszczeń każdego budynku wyznaczają komórki Woronoja, a część budynku
 * to suma jego komórek przecięta z konturem, więc części są rozłączne i sumują się do konturu.
 * Wierzchołek wspólny dla dwóch budynków dostaje budynek o mniejszym symbolu. Grupa, w której
 * któryś budynek nie dostałby części, zostaje bez zmian. Wiersz wejścia znika, gdy część jego
 * budynku jest dalej niż 2 m od wejścia, chyba że to ostatni wiersz tego wejścia.
 *
 * <p>Wymagania: US16.1, NFR-40</p>
 *
 * @since 0.1.0
 */
@Component
public final class PostgisSharedOutlines implements SharedOutlines {

    /**
     * Dostęp do tabel buildings, rooms i entrances.
     */
    private final JdbcClient jdbc;

    /**
     * Tworzy podział konturów na bazie serwera.
     *
     * @param jdbc Dostęp do tabel buildings, rooms i entrances
     */
    public PostgisSharedOutlines(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void split() {
        this.jdbc.sql(
            """
            WITH roomed AS (
                SELECT building.symbol, building.outline FROM buildings building
                WHERE building.detail_level = 'DETAILED' AND EXISTS (
                    SELECT 1 FROM rooms room WHERE room.building_symbol = building.symbol
                )
            ), member AS (
                SELECT one.symbol, one.outline, MIN(two.symbol) AS leader
                FROM roomed one JOIN roomed two ON ST_Equals(one.outline, two.outline)
                GROUP BY one.symbol, one.outline HAVING COUNT(*) > 1
            ), seed AS (
                SELECT DISTINCT ON (member.leader, vertex.geom) member.leader, member.symbol,
                    member.outline, vertex.geom
                FROM member JOIN rooms room ON room.building_symbol = member.symbol
                CROSS JOIN LATERAL ST_DumpPoints(room.outline) AS vertex
                ORDER BY member.leader, vertex.geom, member.symbol
            ), cell AS (
                SELECT seed.leader, (ST_Dump(
                    ST_VoronoiPolygons(
                        ST_Collect(seed.geom), 0, ST_Expand(ST_Extent(seed.outline), 0.01)::geometry
                    )
                )).geom AS area
                FROM seed GROUP BY seed.leader
            ), part AS (
                SELECT seed.symbol, ST_Multi(
                    ST_CollectionExtract(
                        ST_Intersection(
                            seed.outline, ST_SetSRID(ST_Union(cell.area), 4326)
                        ), 3
                    )
                ) AS shape
                FROM cell JOIN seed ON seed.leader = cell.leader
                    AND ST_Contains(cell.area, seed.geom)
                GROUP BY seed.symbol, seed.outline
            ), whole AS (
                SELECT member.leader FROM member LEFT JOIN part ON part.symbol = member.symbol
                GROUP BY member.leader
                HAVING BOOL_AND(part.shape IS NOT NULL AND NOT ST_IsEmpty(part.shape))
            ), result AS (
                SELECT part.symbol, part.shape FROM part JOIN member ON member.symbol = part.symbol
                WHERE member.leader IN (SELECT leader FROM whole)
            ), updated AS (
                UPDATE buildings SET outline = result.shape FROM result
                WHERE buildings.symbol = result.symbol RETURNING buildings.symbol
            )
            DELETE FROM entrances entrance USING result
            WHERE entrance.building_symbol = result.symbol
                AND NOT ST_DWithin(entrance.location::geography, result.shape::geography, 2)
                AND EXISTS (
                    SELECT 1 FROM entrances other
                    LEFT JOIN result kept ON kept.symbol = other.building_symbol
                    WHERE other.id = entrance.id
                        AND other.building_symbol <> entrance.building_symbol
                        AND (kept.symbol IS NULL
                            OR ST_DWithin(other.location::geography, kept.shape::geography, 2))
                )
            """
        ).update();
    }
}
