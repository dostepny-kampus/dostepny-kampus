/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.ShallowEtagHeaderFilter;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

/**
 * Nagłówek ETag z treści planu budynku i odpowiedź 304 bez treści, gdy If-None-Match go zawiera.
 * Działa tylko dla operacji getBuildingPlan.
 *
 * <p>Wymagania: NFR-34, NFR-48</p>
 *
 * @since 0.1.0
 */
@Component
public final class PlanTags extends ShallowEtagHeaderFilter {

    /**
     * Wzorzec ścieżki operacji getBuildingPlan.
     */
    private static final PathPattern PLAN =
        PathPatternParser.defaultInstance.parse("/buildings/{symbol}/plan");

    /**
     * Filtr znaczników planu budynku.
     */
    public PlanTags() {
        super();
    }

    @Override
    public boolean shouldNotFilter(final HttpServletRequest request) {
        return !PlanTags.PLAN.matches(
            PathContainer.parsePath(
                request.getRequestURI().substring(request.getContextPath().length())
            )
        );
    }
}
