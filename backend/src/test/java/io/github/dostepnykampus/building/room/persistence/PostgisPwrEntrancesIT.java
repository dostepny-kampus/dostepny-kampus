/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.persistence;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.SampleBuilding;
import io.github.dostepnykampus.building.room.BuildingPlan;
import io.github.dostepnykampus.building.room.FloorPlans;
import io.github.dostepnykampus.building.room.PlanEntrance;
import io.github.dostepnykampus.building.room.PlanFloor;
import java.time.LocalDate;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dane wpisów warstwy wejść PWr w tabelach entrances i evacuation_exits przy zapisie planu;
 * wartości wymyślone w kształcie danych PWr.
 *
 * <p>Wymagania: BR-24, BR-27, US2.6, US17.1, BR-25</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
@Transactional
final class PostgisPwrEntrancesIT {

    @Test
    void storesPwrEntrancesAndEvacuationExits(final ApplicationContext context) {
        MatcherAssert.assertThat(
            "Wejścia nie mają danych PWr, obchód nie wygrał albo wpis PWr nie stał się wejściem",
            PostgisPwrEntrancesIT.saved(context).sql(
                """
                SELECT CASE WHEN id LIKE 'pwr/%' THEN 'pwr' ELSE id END || '|'
                    || COALESCE(pwr_name, name, '-') || '|'
                    || CASE WHEN marking_source = 'WALKTHROUGH'
                        THEN marking ELSE COALESCE(pwr_marking, marking) END || '|'
                    || COALESCE(approach, '-') || '|' || COALESCE(door_width_cm::text, '-')
                    || '|' || (pwr_marking IS NOT NULL)
                FROM entrances WHERE building_symbol = 'G-952' ORDER BY 1
                """
            ).query(String.class).list(),
            Matchers.contains(
                "o1|Wejście Cesarskie|ACCESSIBLE|Od ul. Wybrzeże.|120|true",
                "o2|-|INACCESSIBLE|-|-|true",
                "pwr|-|INACCESSIBLE|Do wejścia prowadzą schody.|90|true"
            )
        );
    }

    @Test
    void storesEvacuationExitApartFromEntrances(final ApplicationContext context) {
        MatcherAssert.assertThat(
            "Wyjście ewakuacyjne nie trafiło osobno od wejść",
            PostgisPwrEntrancesIT.saved(context).sql(
                """
                SELECT description || '|' || floor_id || '|' || COALESCE(door_width_cm::text, '-')
                FROM evacuation_exits WHERE building_symbol = 'G-952'
                """
            ).query(String.class).list(),
            Matchers.contains("Wyjście ewakuacyjne z pomieszczenia 41|P0|-")
        );
    }

    @Test
    void turnsFartherRecordNearOsmEntranceIntoOwnEntrance(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        new SampleBuilding("G-955", "Budynek z dwojgiem drzwi", "DETAILED")
            .wkt(jdbc, "POLYGON((17 51,17.002 51,17.002 51.002,17 51.002,17 51))");
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, name, main, location, marking,
                marking_date, marking_source)
            VALUES ('o1', 'G-955', 'W-1', TRUE, ST_SetSRID(ST_MakePoint(17.0, 51.0), 4326),
                'NO_DATA', DATE '2026-11-01', 'IMPORT')
            """
        ).update();
        context.getBean(FloorPlans.class).save(
            new BuildingPlan(
                "G-955", List.of(new PlanFloor("P0", "Parter", 0)), List.of(),
                List.of(
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.0, 51.000_1, "INACCESSIBLE", "Wejście boczne",
                        "Drzwi obok wejścia głównego.", 80
                    ),
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.000_05, 51.0, "ACCESSIBLE", "Wejście Cesarskie", null, 120
                    )
                )
            )
        );
        MatcherAssert.assertThat(
            "Dalszy rekord PWr przy wejściu z OpenStreetMap nie stał się osobnym wejściem",
            jdbc.sql(
                """
                SELECT CASE WHEN id LIKE 'pwr/%' THEN 'pwr' ELSE id END || '|' || pwr_name
                    || '|' || pwr_marking || '|' || door_width_cm || '|' || main
                FROM entrances WHERE building_symbol = 'G-955' ORDER BY 1
                """
            ).query(String.class).list(),
            Matchers.contains(
                "o1|Wejście Cesarskie|ACCESSIBLE|120|true",
                "pwr|Wejście boczne|INACCESSIBLE|80|false"
            )
        );
    }

    @Test
    void keepsOsmNameWhenPwrNoteHasNoName(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        new SampleBuilding("G-957", "Budynek z nazwą wejścia w OSM", "DETAILED")
            .wkt(jdbc, "POLYGON((17 51,17.002 51,17.002 51.002,17 51.002,17 51))");
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, name, main, location, marking,
                marking_date, marking_source)
            VALUES ('o1', 'G-957', 'Wejście od ul. Norwida', TRUE,
                ST_SetSRID(ST_MakePoint(17.0, 51.0), 4326), 'NO_DATA', DATE '2026-11-01',
                'IMPORT')
            """
        ).update();
        context.getBean(FloorPlans.class).save(
            new BuildingPlan(
                "G-957", List.of(new PlanFloor("P0", "Parter", 0)), List.of(),
                List.of(
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.000_05, 51.0, "ACCESSIBLE", null,
                        "Do wejścia prowadzą schody.", null
                    )
                )
            )
        );
        MatcherAssert.assertThat(
            "Zastępcza nazwa „Wejście” z planów PWr zasłoniła nazwę z OpenStreetMap",
            jdbc.sql(
                """
                SELECT id || '|' || COALESCE(pwr_name, name) || '|' || pwr_marking
                    || '|' || approach
                FROM entrances WHERE building_symbol = 'G-957'
                """
            ).query(String.class).list(),
            Matchers.contains(
                "o1|Wejście od ul. Norwida|ACCESSIBLE|Do wejścia prowadzą schody."
            )
        );
    }

    @Test
    void storesLayerEditDateAsPwrMarkingDate(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        new SampleBuilding("G-956", "Budynek z datą warstwy", "DETAILED")
            .wkt(jdbc, "POLYGON((17 51,17.002 51,17.002 51.002,17 51.002,17 51))");
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, name, main, location, marking,
                marking_date, marking_source)
            VALUES ('o1', 'G-956', 'W-1', TRUE, ST_SetSRID(ST_MakePoint(17.0, 51.0), 4326),
                'NO_DATA', DATE '2026-11-01', 'IMPORT')
            """
        ).update();
        context.getBean(FloorPlans.class).save(
            new BuildingPlan(
                "G-956", List.of(new PlanFloor("P0", "Parter", 0)), List.of(),
                List.of(
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.000_05, 51.0, "ACCESSIBLE", null, null, null
                    ),
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.0005, 51.0005, "INACCESSIBLE", null, null, null
                    )
                ),
                LocalDate.of(2026, 11, 4)
            )
        );
        MatcherAssert.assertThat(
            "Data edycji warstwy nie stała się datą oznaczenia z planów PWr",
            jdbc.sql(
                """
                SELECT CASE WHEN id LIKE 'pwr/%' THEN 'pwr' ELSE id END || '|' || marking_date
                    || '|' || pwr_marking_date
                FROM entrances WHERE building_symbol = 'G-956' ORDER BY 1
                """
            ).query(String.class).list(),
            Matchers.contains("o1|2026-11-01|2026-11-04", "pwr|2026-11-04|2026-11-04")
        );
    }

    @Test
    void turnsEntranceNoteNearHiddenOsmEntranceIntoOwnEntrance(
        final ApplicationContext context
    ) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        new SampleBuilding("G-958", "Budynek z wejściem z platformą przy emergency", "DETAILED")
            .wkt(jdbc, "POLYGON((17 51,17.002 51,17.002 51.002,17 51.002,17 51))");
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, name, type, main, location, marking,
                marking_date, marking_source)
            SELECT id, 'G-958', NULL, kind, FALSE, ST_SetSRID(ST_MakePoint(lon, 51.0), 4326),
                'NO_DATA', DATE '2026-11-01', 'IMPORT'
            FROM (VALUES ('o1', 'emergency', 17.0), ('o2', 'exit', 17.0005),
                ('o3', 'garage', 17.001)) AS entrance (id, kind, lon)
            """
        ).update();
        context.getBean(FloorPlans.class).save(
            new BuildingPlan(
                "G-958", List.of(new PlanFloor("P0", "Parter", 0)), List.of(),
                List.of(
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.000_05, 51.0, "ACCESSIBLE", null,
                        "Przy wejściu znajduje się platforma.", 120
                    ),
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.000_55, 51.0, "ACCESSIBLE", "Wejście boczne", null, 100
                    ),
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.001_05, 51.0, "INACCESSIBLE", null,
                        "Do wejścia prowadzą schody.", 90
                    )
                )
            )
        );
        MatcherAssert.assertThat(
            "Wpis PWr z opisem wejścia połączył się z ukrytym wejściem z OpenStreetMap",
            jdbc.sql(
                """
                SELECT CASE WHEN id LIKE 'pwr/%' THEN 'pwr' ELSE id END || '|'
                    || COALESCE(type, '-') || '|' || COALESCE(pwr_name, '-') || '|'
                    || COALESCE(pwr_marking, '-') || '|' || COALESCE(approach, '-')
                FROM entrances WHERE building_symbol = 'G-958'
                ORDER BY CASE WHEN id LIKE 'pwr/%' THEN 1 ELSE 0 END,
                    COALESCE(pwr_name, ''), COALESCE(approach, ''), id
                """
            ).query(String.class).list(),
            Matchers.contains(
                "o1|emergency|-|-|-",
                "o2|exit|-|-|-",
                "o3|garage|-|-|-",
                "pwr|-|-|INACCESSIBLE|Do wejścia prowadzą schody.",
                "pwr|-|-|ACCESSIBLE|Przy wejściu znajduje się platforma.",
                "pwr|-|Wejście boczne|ACCESSIBLE|-"
            )
        );
    }

    @Test
    void linksEmptyOrExitNoteToEmergencyOsmEntrance(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        new SampleBuilding("G-959", "Budynek z wyjściem z zaplecza przy emergency", "DETAILED")
            .wkt(jdbc, "POLYGON((17 51,17.002 51,17.002 51.002,17 51.002,17 51))");
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, name, type, main, location, marking,
                marking_date, marking_source)
            SELECT id, 'G-959', NULL, 'emergency', FALSE,
                ST_SetSRID(ST_MakePoint(lon, 51.0), 4326), 'NO_DATA', DATE '2026-11-01', 'IMPORT'
            FROM (VALUES ('o1', 17.0), ('o2', 17.001)) AS entrance (id, lon)
            """
        ).update();
        context.getBean(FloorPlans.class).save(
            new BuildingPlan(
                "G-959", List.of(new PlanFloor("P0", "Parter", 0)), List.of(),
                List.of(
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.000_01, 51.0, "INACCESSIBLE", null, null, null
                    ),
                    PostgisPwrEntrancesIT.pwr(
                        "P0", 17.001_01, 51.0, "ACCESSIBLE", null,
                        "Jest to wyjście z zaplecza.", 90
                    )
                )
            )
        );
        MatcherAssert.assertThat(
            "Pusty wpis albo wyjście z zaplecza przy wejściu emergency stały się osobnym wejściem",
            jdbc.sql(
                """
                SELECT CASE WHEN id LIKE 'pwr/%' THEN 'pwr' ELSE id END || '|'
                    || COALESCE(type, '-') || '|' || COALESCE(approach, '-')
                FROM entrances WHERE building_symbol = 'G-959' ORDER BY 1
                """
            ).query(String.class).list(),
            Matchers.contains(
                "o1|emergency|-",
                "o2|emergency|Jest to wyjście z zaplecza."
            )
        );
    }

    private static JdbcClient saved(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        new SampleBuilding("G-952", "Budynek z wejściami PWr", "DETAILED")
            .wkt(jdbc, "POLYGON((17 51,17.002 51,17.002 51.002,17 51.002,17 51))");
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, name, main, location, marking,
                marking_date, marking_source)
            SELECT id, 'G-952', name, FALSE, ST_SetSRID(ST_MakePoint(lon, lat), 4326), marking,
                DATE '2026-11-01', source
            FROM (VALUES ('o1', 'W-1', 17.0, 51.0, 'NO_DATA', 'IMPORT'),
                ('o2', NULL, 17.001, 51.0, 'INACCESSIBLE', 'WALKTHROUGH'))
                AS entrance (id, name, lon, lat, marking, source)
            """
        ).update();
        final BuildingPlan plan = new BuildingPlan(
            "G-952", List.of(new PlanFloor("P0", "Parter", 0)), List.of(),
            List.of(
                PostgisPwrEntrancesIT.pwr(
                    "P0", 17.000_05, 51.0, "ACCESSIBLE", "Wejście Cesarskie", "Od ul. Wybrzeże.",
                    120
                ),
                PostgisPwrEntrancesIT.pwr(
                    "P0", 17.001, 51.000_05, "ACCESSIBLE", null, null, null
                ),
                PostgisPwrEntrancesIT.pwr(
                    "P0", 17.0005, 51.0005, "INACCESSIBLE", null,
                    "Do wejścia prowadzą schody.", 90
                ),
                new PlanEntrance(
                    "P0", PostgisPwrEntrancesIT.point(17.0002, 51.0003), "ACCESSIBLE",
                    "Wyjście ewakuacyjne", "Wyjście ewakuacyjne z pomieszczenia 41", null, true
                ),
                PostgisPwrEntrancesIT.pwr(
                    "P9", 17.0008, 51.0008, "ACCESSIBLE", null, null, null
                )
            )
        );
        context.getBean(FloorPlans.class).save(plan);
        context.getBean(FloorPlans.class).save(plan);
        return jdbc;
    }

    private static PlanEntrance pwr(
        final String floor, final double lon, final double lat, final String marking,
        final @Nullable String name, final @Nullable String approach,
        final @Nullable Integer width
    ) {
        return new PlanEntrance(
            floor, PostgisPwrEntrancesIT.point(lon, lat), marking, name, approach, width, false
        );
    }

    private static String point(final double lon, final double lat) {
        return String.format("{\"type\":\"Point\",\"coordinates\":[%s,%s]}", lon, lat);
    }
}
