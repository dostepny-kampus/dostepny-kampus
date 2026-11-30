/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Test na pełnym kontekście aplikacji: serwer na losowym porcie, PostGIS i magazyn RustFS
 * w kontenerach oraz punkty HTTP tylko dla testów ({@code FailingController},
 * {@code StrictJsonHttpIT.Binding}). Wszystkie testy z tą adnotacją dzielą jeden kontekst
 * i kontenery; nie dodawaj {@code @SpringBootTest}, {@code @DirtiesContext} ani
 * {@code @MockitoBean}, bo każdy zakłada osobny kontekst.
 *
 * <p>Znacznik {@code kontekst-springa} wyłącza te testy z analizy PIT.</p>
 *
 * @since 0.1.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Tag("kontekst-springa")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "dk.rate-limit.exempt=127.0.0.1", "dk.rate-limit.writes-per-minute=1000000",
        "dk.rate-limit.public-read-per-minute=100"
    }
)
@Import(
    {
        PostgisTestConfiguration.class,
        RustfsTestConfiguration.class,
        IdentityTestConfiguration.class,
        MockMvcTestConfiguration.class,
        FailingController.class,
        StrictJsonHttpIT.Binding.class
    }
)
public @interface IntegrationTest {
}
