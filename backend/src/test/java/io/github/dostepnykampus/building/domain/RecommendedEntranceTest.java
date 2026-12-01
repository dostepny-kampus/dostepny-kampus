/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy reguły wyboru zalecanego wejścia ({@link RecommendedEntrance}).
 *
 * @since 0.1.0
 */
final class RecommendedEntranceTest {

    @Test
    void skipsHiddenInaccessibleAndBlockerEntrances() {
        final Entrance blocked = RecommendedEntranceTest.entry(
            "e-bl", "Główne", false, true, "main"
        );
        final Entrance light = RecommendedEntranceTest.entry(
            "e-ok", "Boczne", false, false, null
        );
        Assertions.assertEquals(
            List.of(Optional.of(light), Optional.empty()),
            List.of(
                new RecommendedEntrance().select(
                    List.of(
                        RecommendedEntranceTest.entry("e-em", "Awaryjne", false, true, "emergency"),
                        RecommendedEntranceTest.entry("e-ex", "Wyjście", false, true, "exit"),
                        RecommendedEntranceTest.entry("e-ga", "Garaż", false, true, "garage"),
                        RecommendedEntranceTest.marked("e-no", "INACCESSIBLE"),
                        RecommendedEntranceTest.marked("e-un", "NO_DATA"),
                        blocked,
                        light
                    ),
                    Map.of("e-bl", 3, "e-ok", 2)
                ),
                new RecommendedEntrance().select(List.of(blocked), Map.of("e-bl", 3))
            ),
            "BR-25 powinno odrzucić ukryte, niedostępne i zablokowane wejścia"
        );
    }

    @Test
    void prefersBarrierFreeThenMainThenSourceNamed() {
        final Entrance named = RecommendedEntranceTest.entry("e-2", "Południe", false, false, null);
        final Entrance main = RecommendedEntranceTest.entry("e-3", "Główne", true, true, null);
        Assertions.assertEquals(
            List.of("e-2", "e-3", "e-2"),
            List.of(
                new RecommendedEntrance().select(
                    List.of(
                        RecommendedEntranceTest.entry("e-1", "Wejście", true, false, null),
                        RecommendedEntranceTest.entry("e-4", " ", false, false, null),
                        RecommendedEntranceTest.entry("e-5", null, false, false, null),
                        named
                    ),
                    Map.of()
                ).orElseThrow().id(),
                new RecommendedEntrance().select(List.of(named, main), Map.of())
                    .orElseThrow().id(),
                new RecommendedEntrance().select(List.of(main, named), Map.of("e-3", 1))
                    .orElseThrow().id()
            ),
            "BR-25 nie zachowało kolejności: bez barier -> główne -> nazwa z danych"
        );
    }

    @Test
    void prefersLighterBarrierThenOriginalOrderForEqualEntrances() {
        final Entrance first = RecommendedEntranceTest.marked("e-1", "ACCESSIBLE");
        final Entrance second = RecommendedEntranceTest.marked("e-2", "ACCESSIBLE");
        final RecommendedEntrance recommendation = new RecommendedEntrance();
        Assertions.assertEquals(
            List.of(Optional.of(second), Optional.of(first)),
            List.of(
                recommendation.select(List.of(first, second), Map.of("e-1", 2, "e-2", 1)),
                recommendation.select(List.of(first, second), Map.of("e-1", 2, "e-2", 2))
            ),
            "BR-25 powinno porównać uciążliwość, a przy remisie zachować kolejność wejść"
        );
    }

    private static Entrance entry(
        final String id, final @Nullable String name, final boolean gen,
        final boolean main, final @Nullable String type
    ) {
        return new Entrance(
            id, new Entrance.Name(name, gen, new Entrance.Approach.Undescribed()), type, main,
            new Entrance.Place("POINT(17 51)", null, new Entrance.Reach.OffPath()),
            new Entrance.Marking("ACCESSIBLE", "2026-10-01", "IMPORT"),
            new Entrance.Layer.Unlisted()
        );
    }

    private static Entrance marked(final String id, final String mark) {
        return new Entrance(
            id, new Entrance.Name("Wejście", true, new Entrance.Approach.Undescribed()),
            null, false,
            new Entrance.Place("POINT(17 51)", null, new Entrance.Reach.OffPath()),
            new Entrance.Marking(mark, "2026-10-01", "IMPORT"),
            new Entrance.Layer.Unlisted()
        );
    }
}
