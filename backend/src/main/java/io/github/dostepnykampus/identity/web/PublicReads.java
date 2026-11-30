/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Odczyty danych publicznych mapy: żądania GET dostępne bez logowania. Ta sama lista otwiera je
 * w regułach dostępu i liczy je w osobnej puli limitu żądań bez logowania.
 *
 * <p>Wymagania: NFR-34</p>
 *
 * @since 0.1.0
 */
final class PublicReads implements RequestMatcher {

    /**
     * Lista ścieżek odczytu danych publicznych.
     */
    private static final List<String> PATHS = List.of(
        "/buildings", "/buildings/locate", "/buildings/{symbol}",
        "/buildings/{symbol}/floors", "/buildings/{symbol}/floors/{floor}/rooms",
        "/buildings/{symbol}/plan",
        "/rooms", "/accessible-paths", "/submissions", "/submissions/{id}",
        "/submissions/{id}/photos/{photo}"
    );

    /**
     * Dopasowanie metody GET i jednej ze ścieżek.
     */
    private final RequestMatcher reads;

    PublicReads() {
        this(
            new OrRequestMatcher(
                PublicReads.PATHS.stream()
                    .<RequestMatcher>map(
                        path -> PathPatternRequestMatcher.withDefaults()
                            .matcher(HttpMethod.GET, path)
                    )
                    .toList()
            )
        );
    }

    private PublicReads(final RequestMatcher reads) {
        this.reads = reads;
    }

    @Override
    public boolean matches(final HttpServletRequest request) {
        return this.reads.matches(request);
    }
}
