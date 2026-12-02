/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.storage;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy adaptera HTTP syntezy mowy Piper ({@link PiperSpeechSynthesis}) z lokalnym serwerem HTTP.
 *
 * @since 0.1.0
 */
final class PiperSpeechSynthesisTest {

    @Test
    void synthesizesWavFromPiperAndReturnsEmptyBytesOnFailureOrBlankUrl() throws IOException {
        final HttpServer server = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0
        );
        final byte[] sample = {82, 73, 70, 70};
        server.createContext(
            "/tts",
            exchange -> {
                exchange.getResponseHeaders().add("Content-Type", "audio/wav");
                exchange.sendResponseHeaders(200, sample.length);
                exchange.getResponseBody().write(sample);
                exchange.close();
            }
        );
        server.start();
        try {
            final PiperSpeechSynthesis live = new PiperSpeechSynthesis(
                new NlpSettings(
                    String.format("http://127.0.0.1:%d", server.getAddress().getPort()),
                    Duration.ofSeconds(1L),
                    Duration.ofSeconds(1L)
                )
            );
            Assertions.assertEquals(
                List.of(4, 0, 0),
                List.of(
                    live.synthesize("Pokazujemy wejście.").length,
                    live.synthesize("   ").length,
                    new PiperSpeechSynthesis(
                        new NlpSettings("", Duration.ofSeconds(1L), Duration.ofSeconds(1L))
                    ).synthesize("Pokazujemy wejście.").length
                ),
                "Adapter Piper powinien zwracać bajty WAV albo pustą tablicę przy braku konfiguracji"
            );
        } finally {
            server.stop(0);
        }
    }
}
