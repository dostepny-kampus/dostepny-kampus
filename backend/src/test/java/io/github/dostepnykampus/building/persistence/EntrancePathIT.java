/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.persistence;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.building.domain.Buildings;
import io.github.dostepnykampus.building.domain.Entrance;
import java.util.Optional;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/**
 * Wejście z karty budynku wie, że prowadzi do niego ścieżka dostosowana: leży na odcinku albo
 * ma jednoznaczne dojście z końca odcinka, z uwagą tego odcinka.
 * Transakcja testu cofa dane, więc nie zostają dla innych testów.
 *
 * <p>Wymagania: US3.3, NFR-19, BR-G6</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
@Transactional
final class EntrancePathIT {

    @Test
    void marksEntrancesOnPathOrWithApproach(final ApplicationContext context) {
        context.getBean(JdbcClient.class).sql(
            """
            DELETE FROM accessible_paths;
            INSERT INTO accessible_paths (id, line, remarks)
            SELECT id, ST_Transform(ST_GeomFromText(line, 2180), 4326), remarks
            FROM (VALUES
                ('krzak', 'LINESTRING(370000 360000,370010 360000)', 'Na ścieżkę wystaje krzak'),
                ('gladka', 'LINESTRING(370000 360050,370010 360050)', NULL),
                ('obok', 'LINESTRING(370000 360100,370010 360100)', NULL)
            ) AS paths (id, line, remarks);
            INSERT INTO buildings (symbol, name, outline, source) VALUES (
                'T-4569', 'Budynek', ST_Transform(
                    ST_Multi(ST_MakeEnvelope(370011,360000,370021,360110,2180)), 4326
                ), 'test'
            );
            INSERT INTO entrances (id, building_symbol, main, location, marking, marking_date,
                marking_source)
            SELECT id, 'T-4569', FALSE, ST_Transform(ST_GeomFromText(point, 2180), 4326),
                'ACCESSIBLE', CURRENT_DATE, 'IMPORT'
            FROM (VALUES
                ('z-uwaga', 'POINT(370010.5 360000)'),
                ('bez-uwagi', 'POINT(370010.5 360050)'),
                ('daleko', 'POINT(370010.5 360080)'),
                ('na-linii', 'POINT(370005 360100)')
            ) AS doors (id, point)
            """
        ).update();
        MatcherAssert.assertThat(
            "Ścieżka do wejścia albo uwaga odcinka nie zgadza się z położeniem wejścia",
            context.getBean(Buildings.class).building("T-4569").orElseThrow().entrances()
                .stream().map(EntrancePathIT::describe).toList(),
            Matchers.contains(
                "bez-uwagi ścieżka", "daleko brak", "na-linii ścieżka",
                "z-uwaga Na ścieżkę wystaje krzak"
            )
        );
    }

    private static String describe(final Entrance entrance) {
        return String.join(
            " ", entrance.id(),
            Optional.of(entrance.place().reach())
                .filter(Entrance.Reach.OnPath.class::isInstance)
                .map(Entrance.Reach.OnPath.class::cast)
                .map(path -> path.remarks().text().orElse("ścieżka"))
                .orElse("brak")
        );
    }
}
