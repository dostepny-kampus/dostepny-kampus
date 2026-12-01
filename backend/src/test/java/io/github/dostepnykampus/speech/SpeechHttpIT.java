/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech;

import io.github.dostepnykampus.IntegrationTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Testy HTTP {@code POST /speech/transcriptions}: 401 bez tokenu i 503 przy braku usługi.
 *
 * @since 0.1.0
 */
@IntegrationTest
final class SpeechHttpIT {

    @Test
    void requiresAuthAndReportsUnavailable(final WebApplicationContext context) throws Exception {
        final MockMvc mvc = context.getBean(MockMvc.class);
        Assertions.assertEquals(
            "401, 503",
            String.format(
                "%d, %d",
                mvc.perform(
                    MockMvcRequestBuilders.post("/speech/transcriptions")
                        .contentType("audio/wav").content(new byte[] {1})
                ).andReturn().getResponse().getStatus(),
                mvc.perform(
                    MockMvcRequestBuilders.post("/speech/transcriptions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer VISITOR")
                        .contentType("audio/wav").content(new byte[] {1})
                ).andReturn().getResponse().getStatus()
            ),
            "Punkt /speech/transcriptions nie zwrócił 401 bez logowania i 503 bez usługi"
        );
    }
}
