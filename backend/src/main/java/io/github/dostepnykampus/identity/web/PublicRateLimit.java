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
import org.springframework.http.HttpHeaders;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Limity żądań bez logowania z jednego adresu klienta (IPv6: prefiksu /64) w oknie jednej minuty,
 * w dwóch pulach: odczyty danych publicznych mapy i pozostałe żądania. Żądanie z nagłówkiem
 * Authorization, które tu dotarło, nie ma ważnego logowania, więc liczy się w puli pozostałych.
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
     * Odczyty danych publicznych.
     */
    private final RequestMatcher reads;

    /**
     * Kubełki odczytów danych publicznych według klucza adresu.
     */
    private final MinuteBuckets readers;

    /**
     * Kubełki pozostałych żądań według klucza adresu.
     */
    private final MinuteBuckets others;

    /**
     * Odpowiedź 429.
     */
    private final TooManyRequests refusal;

    PublicRateLimit(final RateLimitSettings settings, final JsonMapper mapper) {
        this(
            settings, new PublicReads(), new MinuteBuckets(settings.publicReadPerMinute()),
            new MinuteBuckets(settings.publicPerMinute()), new TooManyRequests(mapper)
        );
    }

    private PublicRateLimit(
        final RateLimitSettings settings, final RequestMatcher reads, final MinuteBuckets readers,
        final MinuteBuckets others, final TooManyRequests refusal
    ) {
        this.settings = settings;
        this.reads = reads;
        this.readers = readers;
        this.others = others;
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
            final String key = new ClientKey(request.getRemoteAddr()).value();
            final boolean read = request.getHeader(HttpHeaders.AUTHORIZATION) == null
                && this.reads.matches(request);
            final ConsumptionProbe probe;
            if (read) {
                probe = this.readers.take(key);
            } else {
                probe = this.others.take(key);
            }
            if (probe.isConsumed()) {
                chain.doFilter(request, response);
            } else if (read) {
                this.refusal.send(
                    response, probe,
                    "Limit odczytów bez logowania z tego adresu na minutę wyczerpany"
                );
            } else {
                this.refusal.send(
                    response, probe,
                    "Limit żądań bez logowania z tego adresu na minutę wyczerpany"
                );
            }
        }
    }
}
