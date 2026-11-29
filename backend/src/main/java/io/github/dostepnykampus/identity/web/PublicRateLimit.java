/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.web;

import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Limit żądań bez logowania z jednego adresu klienta w oknie jednej minuty.
 * Żądanie ponad limit dostaje 429 z nagłówkiem Retry-After i nie idzie dalej.
 *
 * <p>Wymagania: NFR-34</p>
 *
 * @since 0.1.0
 */
final class PublicRateLimit extends OncePerRequestFilter {

    /**
     * Ustawienia limitu z adresami bez limitu.
     */
    private final RateLimitSettings settings;

    /**
     * Kubełki według adresu klienta.
     */
    private final MinuteBuckets buckets;

    /**
     * Odpowiedź 429.
     */
    private final TooManyRequests refusal;

    PublicRateLimit(final RateLimitSettings settings, final JsonMapper mapper) {
        this(settings, new MinuteBuckets(settings.publicPerMinute()), new TooManyRequests(mapper));
    }

    private PublicRateLimit(
        final RateLimitSettings settings, final MinuteBuckets buckets,
        final TooManyRequests refusal
    ) {
        this.settings = settings;
        this.buckets = buckets;
        this.refusal = refusal;
    }

    @Override
    public void doFilterInternal(
        final HttpServletRequest request, final HttpServletResponse response,
        final FilterChain chain
    ) throws IOException, ServletException {
        if (request.getUserPrincipal() != null
            || this.settings.exempt().contains(request.getRemoteAddr())) {
            chain.doFilter(request, response);
        } else {
            final ConsumptionProbe probe = this.buckets.take(request.getRemoteAddr());
            if (probe.isConsumed()) {
                chain.doFilter(request, response);
            } else {
                this.refusal.send(
                    response, probe,
                    "Limit żądań bez logowania z tego adresu na minutę wyczerpany"
                );
            }
        }
    }
}
