/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech;

import com.sun.net.httpserver.HttpServer;
import io.github.dostepnykampus.shared.error.ServiceUnavailable;
import io.github.dostepnykampus.speech.application.SpeechService;
import io.github.dostepnykampus.speech.storage.WhisperSpeechEngine;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy {@link SpeechService} i {@link WhisperSpeechEngine} z atrapą {@code whisper-server}.
 *
 * @since 0.1.0
 */
final class WhisperSpeechEngineTest {

    @Test
    void forwardsPolishWavWithPromptAndReadsText() throws IOException {
        final AtomicReference<String> seen = new AtomicReference<>("");
        final HttpServer server = WhisperSpeechEngineTest.stub(200, "{\"text\":\" winda \"}", seen);
        try {
            Assertions.assertEquals(
                "Optional[winda], true",
                String.format(
                    "%s, %b",
                    WhisperSpeechEngineTest.service(server).transcribe(new byte[] {1}),
                    seen.get().contains("name=\"language\"")
                        && seen.get().contains("name=\"prompt\"")
                ),
                "Serwis nie przekazał języka/podpowiedzi albo nie odczytał tekstu"
            );
        } finally {
            server.stop(0);
        }
    }

    @Test
    void returnsEmptyOnBlankAndThrowsOnFailure() throws IOException {
        final HttpServer blank = WhisperSpeechEngineTest.stub(
            200, "{\"text\":\" \"}", new AtomicReference<>()
        );
        final HttpServer fail = WhisperSpeechEngineTest.stub(500, "err", new AtomicReference<>());
        try {
            Assertions.assertAll(
                () -> Assertions.assertEquals(
                    Optional.empty(),
                    WhisperSpeechEngineTest.service(blank).transcribe(new byte[] {1}),
                    "Pusty tekst nie dał braku mowy"
                ),
                () -> Assertions.assertThrows(
                    ServiceUnavailable.class,
                    () -> WhisperSpeechEngineTest.service(fail).transcribe(new byte[] {1}),
                    "Błąd 500 nie rzucił ServiceUnavailable"
                )
            );
        } finally {
            blank.stop(0);
            fail.stop(0);
        }
    }

    private static SpeechService service(final HttpServer server) {
        return new SpeechService(
            new WhisperSpeechEngine(
                new WhisperSpeechEngine.Settings(
                    String.format("http://127.0.0.1:%d", server.getAddress().getPort()),
                    Duration.ofSeconds(5), "winda"
                )
            )
        );
    }

    private static HttpServer stub(
        final int status, final String reply, final AtomicReference<String> seen
    ) throws IOException {
        final HttpServer server = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0
        );
        server.createContext(
            "/inference",
            ex -> {
                seen.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                final byte[] out = reply.getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "application/json");
                ex.sendResponseHeaders(status, out.length);
                ex.getResponseBody().write(out);
                ex.close();
            }
        );
        server.start();
        return server;
    }
}
