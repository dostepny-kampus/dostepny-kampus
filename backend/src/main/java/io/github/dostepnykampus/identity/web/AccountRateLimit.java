/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.web;

import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.Principal;
import tools.jackson.databind.json.JsonMapper;

/**
 * Wspólny limit wszystkich żądań jednego zalogowanego konta w oknie jednej minuty;
 * konto rozpoznaje identyfikator z tokenu. Żądanie ponad limit dostaje 429 z nagłówkiem
 * Retry-After i nie idzie dalej. Żądania bez logowania przechodzą bez liczenia.
 *
 * <p>Wymagania: NFR-34</p>
 *
 * @since 0.1.0
 */
final class AccountRateLimit implements Filter {

    /**
     * Kubełki według konta.
     */
    private final MinuteBuckets buckets;

    /**
     * Odpowiedź 429.
     */
    private final TooManyRequests refusal;

    AccountRateLimit(final int limit, final JsonMapper mapper) {
        this(new MinuteBuckets(limit), new TooManyRequests(mapper));
    }

    private AccountRateLimit(final MinuteBuckets buckets, final TooManyRequests refusal) {
        this.buckets = buckets;
        this.refusal = refusal;
    }

    @Override
    public void doFilter(
        final ServletRequest request, final ServletResponse response, final FilterChain chain
    ) throws IOException, ServletException {
        final HttpServletRequest http = (HttpServletRequest) request;
        final Principal account = http.getUserPrincipal();
        if (account == null) {
            chain.doFilter(request, response);
        } else {
            final ConsumptionProbe probe = this.buckets.take(account.getName());
            if (probe.isConsumed()) {
                chain.doFilter(request, response);
            } else {
                this.refusal.send(
                    (HttpServletResponse) response, probe,
                    "Limit żądań tego konta na minutę wyczerpany"
                );
            }
        }
    }
}
