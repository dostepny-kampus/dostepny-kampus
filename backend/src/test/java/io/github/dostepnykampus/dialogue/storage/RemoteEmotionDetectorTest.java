/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.storage;

import com.sun.net.httpserver.HttpServer;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy adaptera HTTP detekcji emocji ({@link RemoteEmotionDetector}) z lokalnym serwerem HTTP.
 *
 * @since 0.1.0
 */
final class RemoteEmotionDetectorTest {

    @Test
    void callsRemoteEmotionPreservesIronyGuardAndFallsBackWhenUnavailable() throws IOException {
        final HttpServer server = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0
        );
        server.createContext(
            "/emotion",
            exchange -> {
                final byte[] json = "{\"label\":\"fear\",\"score\":0.92,\"tone\":\"REASSURING\"}"
                    .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, json.length);
                exchange.getResponseBody().write(json);
                exchange.close();
            }
        );
        server.start();
        try {
            final RemoteEmotionDetector live = new RemoteEmotionDetector(
                new NlpSettings(
                    String.format("http://127.0.0.1:%d", server.getAddress().getPort()),
                    Duration.ofSeconds(1L),
                    Duration.ofSeconds(1L)
                )
            );
            Assertions.assertEquals(
                List.of(ResponseTone.REASSURING, ResponseTone.CALM, true, ResponseTone.CALM),
                List.of(
                    live.detect("Nie wiem czy znajdę drogę").tone(),
                    live.detect("Świetnie, znowu winda nie działa!").tone(),
                    live.detect("Świetnie, znowu winda nie działa!").ironic(),
                    new RemoteEmotionDetector(
                        new NlpSettings(
                            "http://127.0.0.1:1", Duration.ofMillis(100L), Duration.ofMillis(100L)
                        )
                    ).detect("Ile można, znowu winda zepsuta!").tone()
                ),
                "Adapter powinien używać modelu zdalnego, chronić ironię i wracać do reguł"
            );
        } finally {
            server.stop(0);
        }
    }
}
