/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.persistence;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.building.path.AccessiblePath;
import io.github.dostepnykampus.building.path.AccessiblePaths;
import io.github.dostepnykampus.building.path.AccessibleRamps;
import io.github.dostepnykampus.building.path.PathStore;
import io.github.dostepnykampus.building.path.Ramp;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/**
 * Odcinki ścieżek dostosowanych z bazy jako linie GeoJSON, pochylnie jako punkty GeoJSON;
 * import zastępuje wszystkie odcinki i pochylnie.
 * Transakcja testu cofa odcinki, więc nie zostają dla innych testów.
 *
 * <p>Wymagania: US1.4, NFR-40</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
@Transactional
final class PostgisAccessiblePathsIT {

    @Test
    void readsPathsByIdAsGeoJsonLines(final ApplicationContext context) {
        context.getBean(JdbcClient.class).sql(
            """
            DELETE FROM accessible_paths;
            INSERT INTO accessible_paths (id, line) VALUES
                ('b', 'SRID=4326;LINESTRING(7 8,9 10)'),
                ('a', 'SRID=4326;LINESTRING(1 2,3 4,5 6)')
            """
        ).update();
        MatcherAssert.assertThat(
            "Odcinki nie są według identyfikatora albo linia nie jest GeoJSON z bazy",
            context.getBean(AccessiblePaths.class).all().stream()
                .map(path -> String.join(" ", path.id(), path.line()))
                .toList(),
            Matchers.contains(
                "a {\"type\":\"LineString\",\"coordinates\":[[1,2],[3,4],[5,6]]}",
                "b {\"type\":\"LineString\",\"coordinates\":[[7,8],[9,10]]}"
            )
        );
    }

    @Test
    void replacesPathsWithoutDuplicatesOnSecondImport(final ApplicationContext context) {
        context.getBean(JdbcClient.class).sql(
            "INSERT INTO accessible_paths (id, line) VALUES ('stary', 'SRID=4326;LINESTRING(0 0,1 1)')"
        ).update();
        final PathStore store = context.getBean(PathStore.class);
        final List<AccessiblePath> paths = List.of(
            new AccessiblePath("a", "{\"type\":\"LineString\",\"coordinates\":[[1,2],[3,4]]}")
        );
        store.replace(paths, List.of());
        store.replace(paths, List.of());
        MatcherAssert.assertThat(
            "Ponowny import zdublował odcinki albo zostawił odcinek sprzed importu",
            context.getBean(AccessiblePaths.class).all(),
            Matchers.equalTo(paths)
        );
    }

    @Test
    void storesLineInWorldCoordinates(final ApplicationContext context) {
        context.getBean(PathStore.class).replace(
            List.of(
                new AccessiblePath("a", "{\"type\":\"LineString\",\"coordinates\":[[1,2],[3,4]]}")
            ),
            List.of()
        );
        MatcherAssert.assertThat(
            "Zapisana linia nie ma układu WGS 84",
            context.getBean(JdbcClient.class)
                .sql("SELECT ST_SRID(line) FROM accessible_paths WHERE id = 'a'")
                .query(Integer.class).single(),
            Matchers.equalTo(4326)
        );
    }

    /**
     * Scenariusz: przegladanie-mapy.feature: Serwer łączy tylko jednoznaczną przerwę ścieżek.
     *
     * <p>Wymagania: US1.4, BR-G6</p>
     *
     * @param context Kontekst testowy aplikacji
     */
    @Test
    void closesOnlyUnambiguousGaps(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        jdbc.sql("DELETE FROM accessible_paths").update();
        jdbc.sql(
            """
            INSERT INTO accessible_paths (id, line)
            SELECT id, ST_Transform(ST_GeomFromText(line, 2180), 4326)
            FROM (VALUES
                ('73', 'LINESTRING(370000 360000,370010 360000)'),
                ('74', 'LINESTRING(370010.006 360000,370020 360000)'),
                ('29', 'LINESTRING(370000 360100,370010 360100)'),
                ('32', 'LINESTRING(370010.077 360100,370020 360100)'),
                ('36', 'LINESTRING(370010.077 360100,370020 360102)'),
                ('98', 'LINESTRING(370000 360200,370010 360200)'),
                ('99', 'LINESTRING(370012.583 360200,370020 360200)')
            ) AS paths (id, line)
            """
        ).update();
        MatcherAssert.assertThat(
            "Odczyt ścieżek powinien domknąć tylko jednoznaczną przerwę 6 mm",
            context.getBean(AccessiblePaths.class).all().stream().map(AccessiblePath::id)
                .filter(id -> id.startsWith("join:")).toList(),
            Matchers.contains("join:73:2:74:1")
        );
    }

    /**
     * Scenariusz: przegladanie-mapy.feature: Dojście znika, gdy wejście przestaje być dostępne.
     *
     * <p>Wymagania: US1.4, BR-G6, BR-24</p>
     *
     * @param context Kontekst testowy aplikacji
     */
    @Test
    void usesCurrentEntranceMarkingForApproach(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        jdbc.sql(
            """
            DELETE FROM accessible_paths;
            INSERT INTO accessible_paths (id, line) VALUES (
                'path', ST_Transform(
                    ST_GeomFromText('LINESTRING(370000 360000,370010 360000)', 2180), 4326
                )
            );
            INSERT INTO buildings (symbol, name, outline, source) VALUES (
                'T-3495', 'Budynek', ST_Transform(
                    ST_Multi(ST_MakeEnvelope(370011,360000,370021,360010,2180)), 4326
                ), 'test'
            );
            INSERT INTO entrances (id, building_symbol, main, location, marking, marking_date,
                marking_source, pwr_marking)
            VALUES (
                'door', 'T-3495', TRUE,
                ST_Transform(ST_SetSRID(ST_MakePoint(370011, 360000), 2180), 4326),
                'NO_DATA', CURRENT_DATE, 'IMPORT', 'ACCESSIBLE'
            )
            """
        ).update();
        final AccessiblePaths paths = context.getBean(AccessiblePaths.class);
        final List<String> before = paths.all().stream().map(AccessiblePath::id).toList();
        jdbc.sql(
            """
            UPDATE entrances SET marking = 'INACCESSIBLE', marking_source = 'WALKTHROUGH'
            WHERE building_symbol = 'T-3495'
            """
        ).update();
        MatcherAssert.assertThat(
            "Dojście powinno zniknąć po zmianie oznaczenia na niedostępne",
            List.of(before, paths.all().stream().map(AccessiblePath::id).toList()),
            Matchers.contains(List.of("entrance:path:2:T-3495:door", "path"), List.of("path"))
        );
    }

    @Test
    void keepsRemarksOfPathsFromImport(final ApplicationContext context) {
        final List<AccessiblePath> paths = List.of(
            new AccessiblePath(
                "a", "{\"type\":\"LineString\",\"coordinates\":[[1,2],[3,4]]}",
                "Na ścieżkę wystaje krzak"
            ),
            new AccessiblePath("b", "{\"type\":\"LineString\",\"coordinates\":[[5,6],[7,8]]}")
        );
        context.getBean(PathStore.class).replace(paths, List.of());
        MatcherAssert.assertThat(
            "Odczyt zgubił uwagę odcinka z importu albo dał uwagę odcinkowi bez niej",
            context.getBean(AccessiblePaths.class).all(),
            Matchers.equalTo(paths)
        );
    }

    @Test
    void replacesRampsTogetherWithPaths(final ApplicationContext context) {
        context.getBean(JdbcClient.class).sql(
            "INSERT INTO accessible_ramps (id, point) VALUES ('stara', 'SRID=4326;POINT(0 0)')"
        ).update();
        final PathStore store = context.getBean(PathStore.class);
        final List<Ramp> ramps = List.of(
            new Ramp("2", "{\"type\":\"Point\",\"coordinates\":[17.1,51.1]}"),
            new Ramp("1", "{\"type\":\"Point\",\"coordinates\":[17.2,51.2]}")
        );
        store.replace(List.of(), ramps);
        store.replace(List.of(), ramps);
        MatcherAssert.assertThat(
            "Pochylnie po ponownym imporcie nie są tymi z importu według identyfikatora",
            context.getBean(AccessibleRamps.class).ramps(),
            Matchers.contains(ramps.get(1), ramps.get(0))
        );
    }

    @Test
    void givesNoPathsForEmptyTable(final ApplicationContext context) {
        context.getBean(JdbcClient.class).sql("DELETE FROM accessible_paths").update();
        MatcherAssert.assertThat(
            "Pusta tabela odcinków nie daje pustej listy",
            context.getBean(AccessiblePaths.class).all(),
            Matchers.<AccessiblePath>empty()
        );
    }
}
