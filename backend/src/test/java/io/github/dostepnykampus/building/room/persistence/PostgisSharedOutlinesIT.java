/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.persistence;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.SampleBuilding;
import io.github.dostepnykampus.building.room.BuildingPlan;
import io.github.dostepnykampus.building.room.FloorPlans;
import io.github.dostepnykampus.building.room.PlanFloor;
import io.github.dostepnykampus.building.room.PlanRoom;
import io.github.dostepnykampus.building.room.SharedOutlines;
import java.util.List;
import java.util.Locale;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/**
 * Podział wspólnego konturu dwóch budynków z pomieszczeniami po przeciwnych stronach.
 * Transakcja testu cofa budynki, pomieszczenia i wejścia.
 *
 * <p>Wymagania: US16.1, NFR-40</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
@Transactional
final class PostgisSharedOutlinesIT {

    /**
     * Wspólny kontur: prostokąt około 70 m na 111 m.
     */
    private static final String OUTLINE =
        "POLYGON((17 51,17.001 51,17.001 51.001,17 51.001,17 51))";

    @Test
    void splitsSharedOutlineIntoDisjointParts(final ApplicationContext context) {
        final JdbcClient jdbc = PostgisSharedOutlinesIT.shared(context);
        context.getBean(SharedOutlines.class).split();
        MatcherAssert.assertThat(
            "Części konturu nie są rozłączne",
            jdbc.sql(
                """
                SELECT ST_Area(ST_Intersection(one.outline, two.outline)::geography)
                FROM buildings one, buildings two
                WHERE one.symbol = 'G-961' AND two.symbol = 'G-962'
                """
            ).query(Double.class).single(),
            Matchers.closeTo(0, 0.01)
        );
    }

    @Test
    void sumsPartsToSharedOutline(final ApplicationContext context) {
        final JdbcClient jdbc = PostgisSharedOutlinesIT.shared(context);
        context.getBean(SharedOutlines.class).split();
        MatcherAssert.assertThat(
            "Suma części nie równa się wspólnemu konturowi",
            jdbc.sql(
                """
                SELECT ST_Area(ST_Union(outline)::geography)
                    - ST_Area(ST_GeomFromText(:wkt, 4326)::geography)
                FROM buildings WHERE symbol IN ('G-961', 'G-962')
                """
            ).param("wkt", PostgisSharedOutlinesIT.OUTLINE).query(Double.class).single(),
            Matchers.closeTo(0, 0.01)
        );
    }

    @Test
    void givesEachBuildingPartWithItsOwnRooms(final ApplicationContext context) {
        final JdbcClient jdbc = PostgisSharedOutlinesIT.shared(context);
        context.getBean(SharedOutlines.class).split();
        MatcherAssert.assertThat(
            "Budynek nie dostał części z własnymi pomieszczeniami",
            jdbc.sql(
                """
                SELECT building.symbol FROM buildings building
                WHERE building.symbol IN ('G-961', 'G-962') AND NOT EXISTS (
                    SELECT 1 FROM rooms room WHERE room.building_symbol = building.symbol
                        AND NOT ST_Covers(building.outline, room.outline)
                ) ORDER BY building.symbol
                """
            ).query(String.class).list(),
            Matchers.contains("G-961", "G-962")
        );
    }

    @Test
    void keepsEntranceNearOwnPartAndOnSharedWallAndLastRow(final ApplicationContext context) {
        final JdbcClient jdbc = PostgisSharedOutlinesIT.shared(context);
        context.getBean(SharedOutlines.class).split();
        MatcherAssert.assertThat(
            "Wejścia po podziale nie zostały przy właściwych budynkach",
            jdbc.sql("SELECT id||' '||building_symbol FROM entrances WHERE id LIKE 'w_' ORDER BY 1")
                .query(String.class).list(),
            Matchers.contains("w1 G-961", "w2 G-961", "w2 G-962", "w3 G-962")
        );
    }

    @Test
    void changesNothingOnSecondRun(final ApplicationContext context) {
        final JdbcClient jdbc = PostgisSharedOutlinesIT.shared(context);
        final SharedOutlines outlines = context.getBean(SharedOutlines.class);
        outlines.split();
        final List<String> first = PostgisSharedOutlinesIT.state(jdbc);
        outlines.split();
        MatcherAssert.assertThat(
            "Ponowny podział zmienił kontury albo wejścia",
            PostgisSharedOutlinesIT.state(jdbc), Matchers.equalTo(first)
        );
    }

    @Test
    void leavesBuildingWithoutRoomsUnchanged(final ApplicationContext context) {
        final JdbcClient jdbc = PostgisSharedOutlinesIT.shared(context);
        new SampleBuilding("G-963", "Budynek bez planu", "DETAILED")
            .wkt(jdbc, PostgisSharedOutlinesIT.OUTLINE);
        context.getBean(SharedOutlines.class).split();
        MatcherAssert.assertThat(
            "Budynek bez pomieszczeń stracił wspólny kontur",
            jdbc.sql(
                """
                SELECT ST_Equals(outline, ST_GeomFromText(:wkt, 4326)) FROM buildings
                WHERE symbol = 'G-963'
                """
            ).param("wkt", PostgisSharedOutlinesIT.OUTLINE).query(Boolean.class).single(),
            Matchers.is(true)
        );
    }

    private static List<String> state(final JdbcClient jdbc) {
        return jdbc.sql(
            """
            SELECT symbol || ' ' || ST_AsEWKT(outline) FROM buildings WHERE symbol LIKE 'G-96_'
            UNION ALL SELECT id || ' ' || building_symbol FROM entrances
            ORDER BY 1
            """
        ).query(String.class).list();
    }

    private static JdbcClient shared(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        PostgisSharedOutlinesIT.building(context, "G-961", 5);
        PostgisSharedOutlinesIT.building(context, "G-962", 55);
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, main, location, marking, marking_date,
                marking_source)
            SELECT id, symbol, FALSE, ST_SetSRID(ST_MakePoint(lon, 51.0005), 4326), 'NO_DATA',
                DATE '2026-11-01', 'IMPORT'
            FROM (VALUES ('w1', 'G-961', 17.0), ('w1', 'G-962', 17.0),
                ('w2', 'G-961', 17 + 35 / 70197.0), ('w2', 'G-962', 17 + 35 / 70197.0),
                ('w3', 'G-962', 17.0)) AS entrance (id, symbol, lon)
            """
        ).update();
        return jdbc;
    }

    private static void building(
        final ApplicationContext context, final String symbol, final double east
    ) {
        new SampleBuilding(symbol, "Budynek ze wspólnym konturem", "DETAILED")
            .wkt(context.getBean(JdbcClient.class), PostgisSharedOutlinesIT.OUTLINE);
        context.getBean(FloorPlans.class).save(
            new BuildingPlan(
                symbol, List.of(new PlanFloor("P0", "Parter", 0)),
                List.of(
                    new PlanRoom(
                        "1", "P0", "101", "Sala dydaktyczna", PostgisSharedOutlinesIT.box(east)
                    )
                ),
                List.of()
            )
        );
    }

    private static String box(final double east) {
        final double lon = 1 / 70_197.0;
        final double west = 17 + east * lon;
        return String.format(
            Locale.ROOT,
            String.join(
                "",
                "{\"type\":\"MultiPolygon\",\"coordinates\":[[[[%1$.9f,51.0004],[%2$.9f,51.0004],",
                "[%2$.9f,51.0005],[%1$.9f,51.0005],[%1$.9f,51.0004]]]]}"
            ),
            west, west + 10 * lon
        );
    }
}
