/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Wybór zalecanego wejścia budynku z uwzględnieniem przyjętych barier.
 *
 * <p>Wymagania: BR-25</p>
 *
 * @since 0.1.0
 */
public final class RecommendedEntrance {

    /** Rodzaje wejść, które nie służą osobom odwiedzającym. */
    private static final Set<String> HIDDEN = Set.of("emergency", "exit", "garage");

    /** Uciążliwość oznaczająca blokadę wejścia. */
    private static final int BLOCKER = 3;

    /**
     * Wybiera dostępne wejście bez blokady. Przy równej uciążliwości wybiera wejście główne,
     * następnie wejście z nazwą z danych, a przy remisie zachowuje kolejność wejść.
     *
     * <p>TODO(#4902) Udostępnić wynik przez API budynku.</p>
     *
     * @param entrances Wejścia budynku w kolejności z danych
     * @param severities Najwyższa uciążliwość przyjętych barier przy danym identyfikatorze wejścia
     * @return Zalecane wejście albo pusty wynik, gdy brak odpowiedniego wejścia
     */
    public Optional<Entrance> select(
        final List<Entrance> entrances, final Map<String, Integer> severities
    ) {
        final Comparator<Entrance> order = Comparator
            .<Entrance>comparingInt(item -> severities.getOrDefault(item.id(), 0))
            .thenComparing(item -> !item.main())
            .thenComparing(item -> !this.hasSourceName(item));
        return entrances.stream()
            .filter(this::isVisitorEntrance)
            .filter(item -> "ACCESSIBLE".equals(item.marking().marking()))
            .filter(item -> severities.getOrDefault(item.id(), 0) < RecommendedEntrance.BLOCKER)
            .reduce((first, second) -> order.compare(first, second) <= 0 ? first : second);
    }

    private boolean isVisitorEntrance(final Entrance entrance) {
        final String kind = entrance.type();
        return kind == null || !RecommendedEntrance.HIDDEN.contains(kind);
    }

    private boolean hasSourceName(final Entrance entrance) {
        final String text = entrance.name().text();
        return !entrance.name().generated() && text != null && !text.isBlank();
    }
}
