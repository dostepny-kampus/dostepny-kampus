/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.web;

import io.github.dostepnykampus.IntegrationTest;
import jakarta.servlet.Filter;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

/**
 * Limit konta obejmuje także żądania odrzucane z powodu braku uprawnień.
 *
 * <p>Wymagania: NFR-34</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
final class RateLimitChainHttpIT {

    @Test
    void limitsAccountBeforeCheckingPermissions(final FilterChainProxy security) {
        final List<Filter> filters = security.getFilters("/me");
        final Filter account = filters.stream().filter(AccountRateLimit.class::isInstance)
            .findFirst().orElseThrow();
        final Filter authorization = filters.stream().filter(AuthorizationFilter.class::isInstance)
            .findFirst().orElseThrow();
        MatcherAssert.assertThat(
            "Odmowa uprawnień omija limit konta",
            filters.indexOf(account), Matchers.lessThan(filters.indexOf(authorization))
        );
    }
}
