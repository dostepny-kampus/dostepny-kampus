/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.speech.api.SpeechRecognition;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Testy HTTP {@code POST /speech/transcriptions}: 401 bez tokenu, 400 dla złego WAV,
 * 413 ponad limit i 503 przy braku usługi.
 *
 * @since 0.1.0
 */
@IntegrationTest
final class SpeechHttpIT {

    @Test
    void enforcesAuthLimitsAndUnavailable(final WebApplicationContext context) throws Exception {
        final MockMvc mvc = context.getBean(MockMvc.class);
        Assertions.assertEquals(
            "401, 400, 413, 503",
            String.format(
                "%d, %d, %d, %d",
                mvc.perform(
                    MockMvcRequestBuilders.post("/speech/transcriptions")
                        .contentType("audio/wav").content(new byte[] {1})
                ).andReturn().getResponse().getStatus(),
                mvc.perform(
                    MockMvcRequestBuilders.post("/speech/transcriptions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer VISITOR")
                        .contentType("audio/wav").content(new byte[] {1})
                ).andReturn().getResponse().getStatus(),
                mvc.perform(
                    MockMvcRequestBuilders.post("/speech/transcriptions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer VISITOR")
                        .contentType("audio/wav")
                        .content(new byte[SpeechRecognition.MAX_BYTES + 1])
                ).andReturn().getResponse().getStatus(),
                mvc.perform(
                    MockMvcRequestBuilders.post("/speech/transcriptions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer VISITOR")
                        .contentType("audio/wav")
                        .content(new WavSample(32_000, 64).bytes())
                ).andReturn().getResponse().getStatus()
            ),
            "Punkt /speech/transcriptions nie zwrócił kolejno 401, 400, 413 i 503"
        );
    }
}
