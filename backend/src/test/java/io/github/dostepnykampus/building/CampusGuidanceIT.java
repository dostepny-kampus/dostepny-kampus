/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.SampleBuilding;
import io.github.dostepnykampus.building.api.CampusGuidance;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/**
 * Odczyt wskazówek dostępności przez publiczne API modułu budynków.
 *
 * <p>Wymagania: BR-25, US18.1</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
@Transactional
final class CampusGuidanceIT {

    @Test
    void selectsAnotherEntranceWhenMainIsBlocked(final ApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        new SampleBuilding("G-4902", "Budynek wskazówek", "BASIC").wkt(
            jdbc, "POLYGON((17 51,17.001 51,17.001 51.001,17 51.001,17 51))"
        );
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, main, location, marking,
                marking_date, marking_source)
            SELECT id, 'G-4902', main, ST_SetSRID(ST_MakePoint(17, 51), 4326),
                'ACCESSIBLE', DATE '2026-11-01', 'IMPORT'
            FROM (VALUES ('node/49021', TRUE), ('node/49022', FALSE)) AS entry (id, main)
            """
        ).update();
        final CampusGuidance guidance = context.getBean(CampusGuidance.class);
        Assertions.assertEquals(
            List.of(Optional.of("node/49021"), Optional.of("node/49022"), Optional.empty()),
            List.of(
                guidance.entrance("G-4902", Map.of()).map(CampusGuidance.EntranceView::id),
                guidance.entrance("G-4902", Map.of("node/49021", 3))
                    .map(CampusGuidance.EntranceView::id),
                guidance.entrance("G-UNKNOWN", Map.of()).map(CampusGuidance.EntranceView::id)
            ),
            "Publiczne API powinno wybierać wejście z uwzględnieniem blokady"
        );
    }

    @Test
    void distinguishesKnownBuildingFromUnknown(final ApplicationContext context) {
        final CampusGuidance guidance = context.getBean(CampusGuidance.class);
        Assertions.assertEquals(
            List.of(Optional.of("A-1"), Optional.empty(), true),
            List.of(
                guidance.building("A-1").map(CampusGuidance.BuildingSummary::symbol),
                guidance.building("G-UNKNOWN").map(CampusGuidance.BuildingSummary::symbol),
                guidance.symbols().contains("A-1")
            ),
            "Nieznany symbol powinien dać pusty wynik, a zbiór symboli zawierać A-1"
        );
    }

    @Test
    void listsLiftStopsAndToiletFloorsFromPlans(final ApplicationContext context) {
        CampusGuidanceIT.plan(context.getBean(JdbcClient.class));
        Assertions.assertEquals(
            List.of(
                new CampusGuidance.LiftStop("shaft-a", "L0", "Parter"),
                new CampusGuidance.ToiletFloor("L0", "Parter", true),
                new CampusGuidance.LiftStop("shaft-a", "L1", "1 piętro")
            ),
            context.getBean(CampusGuidance.class).facilities("G-4903"),
            "Winda i toaleta powinny pochodzić z planów i zachować kolejność pięter"
        );
    }

    @Test
    void findsRoomOnItsFloor(final ApplicationContext context) {
        CampusGuidanceIT.plan(context.getBean(JdbcClient.class));
        Assertions.assertEquals(
            List.of(new CampusGuidance.RoomMatch("room", "123", "L1", "1 piętro")),
            context.getBean(CampusGuidance.class).rooms("G-4903", "12"),
            "API powinno zwrócić rzeczywiste piętro i identyfikator sali"
        );
    }

    private static void plan(final JdbcClient jdbc) {
        new SampleBuilding("G-4903", "Budynek z planem", "DETAILED").wkt(
            jdbc, "POLYGON((17 51,17.001 51,17.001 51.001,17 51.001,17 51))"
        );
        jdbc.sql(
            """
            INSERT INTO floors (building_symbol, id, label, sort_order) VALUES
                ('G-4903', 'L0', 'Parter', 0), ('G-4903', 'L1', '1 piętro', 1)
            """
        ).update();
        jdbc.sql(
            """
            INSERT INTO rooms (building_symbol, floor_id, id, number, function, category, outline,
                label_point, labelled, lift_id)
            SELECT 'G-4903', floor, id, number, category, category, shape,
                ST_PointOnSurface(shape), TRUE, shaft
            FROM (VALUES
                ('L1', 'l1', NULL, 'ELEVATOR', 'shaft-a'),
                ('L0', 'l0', NULL, 'ELEVATOR', 'shaft-a'),
                ('L0', 'wc', NULL, 'ACCESSIBLE_TOILET', NULL),
                ('L1', 'room', '123', 'CLASSROOM', NULL)
            ) AS place (floor, id, number, category, shaft),
            LATERAL (
                SELECT 'SRID=4326;MULTIPOLYGON(((17 51,17.0005 51,17.0005 51.0005,17 51)))'
                    ::geometry AS shape
            ) AS form
            """
        ).update();
    }
}
