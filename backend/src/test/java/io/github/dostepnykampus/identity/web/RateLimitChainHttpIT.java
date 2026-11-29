/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.web;

import io.github.dostepnykampus.IntegrationTest;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.context.WebApplicationContext;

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
    void limitsAccountBeforeCheckingPermissions(final WebApplicationContext context) {
        final List<?> types = context.getBean(FilterChainProxy.class).getFilters("/me").stream()
            .map(Object::getClass).toList();
        MatcherAssert.assertThat(
            "Odmowa uprawnień omija limit konta",
            types.indexOf(AccountRateLimit.class),
            Matchers.allOf(
                Matchers.greaterThanOrEqualTo(0),
                Matchers.lessThan(types.indexOf(AuthorizationFilter.class))
            )
        );
    }
}
