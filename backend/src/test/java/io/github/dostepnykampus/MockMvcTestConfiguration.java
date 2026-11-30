/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus;

import jakarta.servlet.Filter;
import java.util.stream.Stream;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Jedno {@code MockMvc} dla wszystkich testów HTTP.
 *
 * <p>Każda odpowiedź przechodzi przez {@link OpenApiContract}, więc test nie
 * dopisuje tej kontroli sam i nie może jej pominąć. Żądania idą przez filtry
 * zabezpieczeń serwera, więc operacja z rolą w kontrakcie wymaga w teście
 * tożsamości, np. {@link AsCollector}, a potem przez filtr znaczników ETag planu
 * budynku, gdy kontekst ma moduł budynków, jak na serwerze.</p>
 *
 * @since 0.1.0
 */
@TestConfiguration(proxyBeanMethods = false)
public final class MockMvcTestConfiguration {

    /**
     * Tworzy konfigurację; konstruktor wywołuje tylko Spring przez refleksję.
     */
    private MockMvcTestConfiguration() {
    }

    /**
     * Wspólne {@code MockMvc} z kontrolą kontraktu przy każdej odpowiedzi.
     *
     * @param context Kontekst aplikacji z kontrolerami
     * @param security Filtry zabezpieczeń serwera
     * @param tags Filtr znaczników ETag planu budynku; brak w kontekście bez modułu budynków
     * @return Klient żądań do kontrolerów aplikacji
     */
    @Bean
    static MockMvc mvc(
        final WebApplicationContext context,
        @Qualifier("springSecurityFilterChain") final Filter security,
        @Qualifier("planTags") final ObjectProvider<Filter> tags
    ) {
        return MockMvcBuilders.webAppContextSetup(context)
            .addFilters(Stream.concat(Stream.of(security), tags.stream()).toArray(Filter[]::new))
            .alwaysExpect(new OpenApiContract())
            .build();
    }
}
