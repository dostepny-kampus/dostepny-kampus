/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity;

import io.github.dostepnykampus.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Limit żądań bez logowania to 60 na minutę z jednego adresu: 61. żądanie dostaje 429
 * {@code application/problem+json} z nagłówkiem Retry-After, także z obcym nagłówkiem
 * Authorization, a inny adres, ważne logowanie i adres z listy wyjątków liczą się osobno
 * albo wcale. Odczyty danych publicznych mają osobną, większą pulę (w testach 100), a adresy
 * IPv6 z jednego prefiksu /64 dzielą pulę.
 *
 * <p>Wymagania: NFR-34</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
final class PublicRateLimitHttpIT {

    @Test
    void limitsInvalidBearerTokensAndUnauthenticatedDenials(
        final WebApplicationContext context
    ) throws Exception {
        final List<Integer> statuses = new ArrayList<>(60);
        for (int idx = 0; idx < 60; idx += 1) {
            statuses.add(
                PublicRateLimitHttpIT.get(context, "198.51.100.10", "Bearer niepoprawny")
                    .getStatus()
            );
        }
        MatcherAssert.assertThat(
            "Niepoprawny Bearer ominął limit albo był liczony wielokrotnie",
            List.of(
                statuses.stream().allMatch(status -> status == 401),
                PublicRateLimitHttpIT.get(context, "198.51.100.10", "Bearer niepoprawny")
                    .getStatus() == 429
            ),
            Matchers.contains(true, true)
        );
    }

    @Test
    void refusesSixtyFirstRequestInMinute(final WebApplicationContext context)
        throws Exception {
        final List<Integer> statuses = new ArrayList<>(60);
        for (int idx = 0; idx < 60; idx += 1) {
            statuses.add(PublicRateLimitHttpIT.get(context, "198.51.100.7", "", "/me").getStatus());
        }
        final MockHttpServletResponse refused = PublicRateLimitHttpIT.get(
            context, "198.51.100.7", "", "/me"
        );
        MatcherAssert.assertThat(
            "60 żądań nie dało 401 albo 61. nie dało 429 z Retry-After problem+json",
            "%b %d %b %s %d".formatted(
                statuses.stream().allMatch(status -> status == 401),
                refused.getStatus(),
                refused.getHeader(HttpHeaders.RETRY_AFTER) != null,
                refused.getContentType(),
                PublicRateLimitHttpIT.get(context, "198.51.100.8", "", "/me").getStatus()
            ),
            Matchers.equalTo("true 429 true application/problem+json 401")
        );
    }

    @Test
    void countsForeignAuthorizationHeaderAndSkipsValidTokenOrExemptAddress(
        final WebApplicationContext context
    ) throws Exception {
        final List<Integer> disguised = new ArrayList<>(60);
        for (int idx = 0; idx < 60; idx += 1) {
            disguised.add(
                PublicRateLimitHttpIT.get(context, "198.51.100.9", "Basic eDp4").getStatus()
            );
        }
        final MockHttpServletResponse refused = PublicRateLimitHttpIT.get(
            context, "198.51.100.9", "Basic eDp4"
        );
        final List<Integer> exempt = new ArrayList<>(61);
        for (int idx = 0; idx < 61; idx += 1) {
            exempt.add(
                PublicRateLimitHttpIT.get(context, "127.0.0.1", "Basic eDp4").getStatus()
            );
        }
        MatcherAssert.assertThat(
            "Obcy nagłówek ominął limit, ważny token zużył limit albo wyjątek dostał 429",
            "%b %d %b %s %d %b".formatted(
                disguised.stream().allMatch(status -> status == 200),
                refused.getStatus(),
                refused.getHeader(HttpHeaders.RETRY_AFTER) != null,
                refused.getContentType(),
                PublicRateLimitHttpIT.get(context, "198.51.100.9", "Bearer VISITOR")
                    .getStatus(),
                exempt.stream().allMatch(status -> status == 200)
            ),
            Matchers.equalTo("true 429 true application/problem+json 200 true")
        );
    }

    @Test
    void countsPublicReadsInOwnPool(final WebApplicationContext context) throws Exception {
        final List<Integer> reads = new ArrayList<>(100);
        for (int idx = 0; idx < 100; idx += 1) {
            reads.add(PublicRateLimitHttpIT.get(context, "198.51.100.20", "").getStatus());
        }
        MatcherAssert.assertThat(
            "Odczyty danych publicznych nie mają osobnej puli albo pula zabrała inne żądania",
            "%b %d %d".formatted(
                reads.stream().allMatch(status -> status == 200),
                PublicRateLimitHttpIT.get(context, "198.51.100.20", "").getStatus(),
                PublicRateLimitHttpIT.get(context, "198.51.100.20", "", "/me").getStatus()
            ),
            Matchers.equalTo("true 429 401")
        );
    }

    @Test
    void countsBuildingPlanInReadPool(final WebApplicationContext context) throws Exception {
        for (int idx = 0; idx < 100; idx += 1) {
            PublicRateLimitHttpIT.get(context, "198.51.100.21", "", "/buildings/G-999/plan");
        }
        MatcherAssert.assertThat(
            "Odczyt planu budynku nie liczy się w puli odczytów danych publicznych",
            "%d %d".formatted(
                PublicRateLimitHttpIT.get(context, "198.51.100.21", "").getStatus(),
                PublicRateLimitHttpIT.get(context, "198.51.100.21", "", "/me").getStatus()
            ),
            Matchers.equalTo("429 401")
        );
    }

    @Test
    void sharesPoolWithinNetworkPrefix(final WebApplicationContext context) throws Exception {
        final List<Integer> statuses = new ArrayList<>(60);
        for (int idx = 0; idx < 60; idx += 1) {
            statuses.add(
                PublicRateLimitHttpIT.get(context, "2001:db8:0:a::1", "", "/me").getStatus()
            );
        }
        MatcherAssert.assertThat(
            "Adres z tego samego /64 ominął limit albo inny /64 dostał 429",
            "%b %d %d".formatted(
                statuses.stream().allMatch(status -> status == 401),
                PublicRateLimitHttpIT.get(context, "2001:db8:0:a::2", "", "/me").getStatus(),
                PublicRateLimitHttpIT.get(context, "2001:db8:0:b::1", "", "/me").getStatus()
            ),
            Matchers.equalTo("true 429 401")
        );
    }

    private static MockHttpServletResponse get(
        final WebApplicationContext context, final String address, final String authorization
    ) throws Exception {
        return PublicRateLimitHttpIT.get(context, address, authorization, "/buildings");
    }

    private static MockHttpServletResponse get(
        final WebApplicationContext context, final String address, final String authorization,
        final String path
    ) throws Exception {
        final MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(path);
        if (!authorization.isEmpty()) {
            request.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return context.getBean(MockMvc.class).perform(
            request.with(
                servlet -> {
                    servlet.setRemoteAddr(address);
                    return servlet;
                }
            )
        ).andReturn().getResponse();
    }
}
