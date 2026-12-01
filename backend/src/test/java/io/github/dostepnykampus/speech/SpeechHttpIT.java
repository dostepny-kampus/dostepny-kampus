/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.speech.application.SpeechService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Testy HTTP {@code POST /speech/transcriptions}: 401, 400, 413 i 503.
 *
 * @since 0.1.0
 */
@IntegrationTest
final class SpeechHttpIT {

    @Test
    void enforcesAuthAndStatusCodes(final WebApplicationContext context) throws Exception {
        final MockMvc mvc = context.getBean(MockMvc.class);
        Assertions.assertEquals(
            "401, 400, 413, 503",
            String.format(
                "%d, %d, %d, %d",
                mvc.perform(
                    MockMvcRequestBuilders.post("/speech/transcriptions")
                        .contentType("audio/wav").content(WhisperSpeechEngineTest.wav())
                ).andReturn().getResponse().getStatus(),
                SpeechHttpIT.post(mvc, new byte[2]),
                SpeechHttpIT.post(mvc, new byte[SpeechService.MAX_BYTES + 1]),
                SpeechHttpIT.post(mvc, WhisperSpeechEngineTest.wav())
            ),
            "Kody odpowiedzi /speech/transcriptions nie zgadzają się z kontraktem"
        );
    }

    private static int post(final MockMvc mvc, final byte[] body) throws Exception {
        return mvc.perform(
            MockMvcRequestBuilders.post("/speech/transcriptions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer VISITOR")
                .contentType("audio/wav").content(body)
        ).andReturn().getResponse().getStatus();
    }
}
