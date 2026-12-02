/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.domain;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy deterministycznej trasy do sali ({@link RoomRoute}).
 *
 * @since 0.1.0
 */
final class RoomRouteTest {

    /** Parter w przykładowym budynku. */
    private static final Floor GROUND = new Floor("p0", "Parter", 0);

    /** Drugie piętro w przykładowym budynku. */
    private static final Floor SECOND = new Floor("p2", "2 piętro", 2);

    /** Wszystkie piętra w nieposortowanej kolejności. */
    private static final List<Floor> FLOORS = List.of(
        RoomRouteTest.SECOND, RoomRouteTest.GROUND, new Floor("p1", "1 piętro", 1)
    );

    /** Punkt bazowy wejścia w układzie WGS84 na kampusie. */
    private static final RoomRoute.Spot ORIGIN = new RoomRoute.Spot(17.059_89d, 51.109_16d);

    /** Docelowa sala na drugim piętrze. */
    private static final RoomRoute.Target ROOM = new RoomRoute.Target(
        "r-329", "329", RoomRouteTest.SECOND, RoomRouteTest.moved(113.0d, 10.0d)
    );

    @Test
    void routesThroughNearestLiftAndUsesUpstairsShaftSpot() {
        final RoomRoute.Entry entry = RoomRouteTest.entry("e-1", "p0");
        Assertions.assertEquals(
            new RoomRoute.Outcome.ViaLift(
                entry, RoomRouteTest.GROUND, false,
                new RoomRoute.LiftStep("best", List.of("Parter", "1 piętro", "2 piętro"), 30),
                65
            ),
            new RoomRoute(
                RoomRouteTest.FLOORS,
                List.of(
                    RoomRouteTest.lift("near", "p0", 5.0d, 0.0d, Set.of("p0", "p1")),
                    RoomRouteTest.lift("far", "p0", 60.0d, 0.0d, Set.of("p0", "p2")),
                    RoomRouteTest.lift("best", "p0", 28.0d, 6.0d, Set.of("p0", "p1", "p2")),
                    RoomRouteTest.lift("best", "p2", 48.0d, 6.0d, Set.of("p0", "p1", "p2"))
                )
            ).plan(RoomRouteTest.ROOM, entry),
            "Trasa między piętrami powinna wybrać najbliższą windę i użyć jej punktu na piętrze sali"
        );
    }

    @Test
    void walksOnSameFloorAndEnforcesFiveMeterMinimum() {
        final RoomRoute.Entry entry = RoomRouteTest.entry("e-2", "p2");
        final RoomRoute route = new RoomRoute(RoomRouteTest.FLOORS, List.of());
        Assertions.assertEquals(
            List.of(
                new RoomRoute.Outcome.SameFloor(entry, RoomRouteTest.SECOND, false, 115),
                new RoomRoute.Outcome.SameFloor(entry, RoomRouteTest.SECOND, false, 5)
            ),
            List.of(
                route.plan(RoomRouteTest.ROOM, entry),
                route.plan(
                    new RoomRoute.Target(
                        "r-200", "200", RoomRouteTest.SECOND, RoomRouteTest.moved(1.0d, 0.0d)
                    ),
                    entry
                )
            ),
            "Trasa na jednym piętrze nie wymaga windy i zaokrągla odległość do co najmniej 5 m"
        );
    }

    @Test
    void assumesGroundFloorAndHandlesMissingFloorOrLift() {
        final RoomRoute.Entry entry = RoomRouteTest.entry("e-3", "");
        Assertions.assertEquals(
            List.of(
                new RoomRoute.Outcome.ViaLift(
                    entry, RoomRouteTest.GROUND, true,
                    new RoomRoute.LiftStep("single", List.of("Parter", "2 piętro"), 30),
                    85
                ),
                new RoomRoute.Outcome.NoEntrance(),
                new RoomRoute.Outcome.NoLift()
            ),
            List.of(
                new RoomRoute(
                    RoomRouteTest.FLOORS,
                    List.of(RoomRouteTest.lift("single", "p0", 30.0d, 0.0d, Set.of("p0", "p2")))
                ).plan(RoomRouteTest.ROOM, entry),
                new RoomRoute(List.of(RoomRouteTest.SECOND), List.of())
                    .plan(RoomRouteTest.ROOM, entry),
                new RoomRoute(
                    RoomRouteTest.FLOORS,
                    List.of(
                        RoomRouteTest.lift("a", "p1", 10.0d, 0.0d, Set.of("p1", "p2")),
                        RoomRouteTest.lift("b", "p0", 10.0d, 0.0d, Set.of("p0", "p1"))
                    )
                ).plan(RoomRouteTest.ROOM, entry)
            ),
            "Brak piętra wejścia ma przyjąć parter, a brak piętra lub windy zwrócić powód"
        );
    }

    private static RoomRoute.Entry entry(final String id, final String floor) {
        return new RoomRoute.Entry(id, "Wejście", floor, RoomRouteTest.ORIGIN);
    }

    private static RoomRoute.Lift lift(
        final String shaft, final String floor,
        final double east, final double north, final Set<String> floors
    ) {
        return new RoomRoute.Lift(shaft, floor, RoomRouteTest.moved(east, north), floors);
    }

    private static RoomRoute.Spot moved(final double east, final double north) {
        return new RoomRoute.Spot(
            RoomRouteTest.ORIGIN.longitude() + east / 69_970.0d,
            RoomRouteTest.ORIGIN.latitude() + north / 111_195.0d
        );
    }
}
