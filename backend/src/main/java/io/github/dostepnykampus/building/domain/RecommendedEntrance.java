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
 * @param severities Najwyższa uciążliwość przyjętych barier według identyfikatora wejścia
 * @since 0.1.0
 */
public record RecommendedEntrance(Map<String, Integer> severities) {

    /** Rodzaje wejść, które nie służą osobom odwiedzającym. */
    private static final Set<String> HIDDEN = Set.of("emergency", "exit", "garage");

    /**
     * Utrwala stan barier przy wejściach.
     *
     * @param severities Najwyższa uciążliwość przyjętych barier według identyfikatora wejścia
     */
    public RecommendedEntrance {
        severities = Map.copyOf(severities);
    }

    /**
     * Wybiera dostępne wejście bez blokady. Przy równej uciążliwości wybiera wejście główne,
     * następnie wejście z nazwą z danych, a przy remisie zachowuje kolejność wejść.
     *
     * <p>TODO(#4902) Udostępnić wynik przez API budynku.</p>
     *
     * @param entrances Wejścia budynku w kolejności z danych
     * @return Zalecane wejście albo pusty wynik, gdy brak odpowiedniego wejścia
     */
    public Optional<Entrance> select(final List<Entrance> entrances) {
        return entrances.stream()
            .filter(RecommendedEntrance::isVisitorEntrance)
            .filter(item -> "ACCESSIBLE".equals(item.marking().marking()))
            .filter(item -> this.severity(item) < 3)
            .sorted(this.ordering())
            .findFirst();
    }

    private Comparator<Entrance> ordering() {
        return Comparator.comparingInt(this::severity)
            .thenComparing(item -> !item.main())
            .thenComparing(item -> !RecommendedEntrance.hasSourceName(item));
    }

    private int severity(final Entrance entrance) {
        return this.severities.getOrDefault(entrance.id(), 0);
    }

    private static boolean isVisitorEntrance(final Entrance entrance) {
        final String kind = entrance.type();
        return kind == null || !RecommendedEntrance.HIDDEN.contains(kind);
    }

    private static boolean hasSourceName(final Entrance entrance) {
        final String text = entrance.name().text();
        return !entrance.name().generated() && text != null && !text.isBlank();
    }
}
