/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech;

import com.sun.net.httpserver.HttpServer;
import io.github.dostepnykampus.shared.error.ServiceUnavailable;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Testy {@link SpeechController} i {@link WhisperSpeechEngine} z atrapą {@code whisper-server}.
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
                List.of(Map.of("speechDetected", true, "text", "winda"), true, true),
                List.of(
                    WhisperSpeechEngineTest.controller(server).transcribe(
                        WhisperSpeechEngineTest.wav()
                    ),
                    seen.get().contains("name=\"language\""),
                    seen.get().contains("name=\"prompt\"")
                ),
                "Kontroler lub adapter nie przekazał języka/podpowiedzi albo nie odczytał tekstu"
            );
        } finally {
            server.stop(0);
        }
    }

    @Test
    void returnsNoSpeechOnBlankReply() throws IOException {
        final HttpServer blank = WhisperSpeechEngineTest.stub(
            200, "{\"text\":\" \"}", new AtomicReference<>()
        );
        try {
            Assertions.assertEquals(
                Map.of("speechDetected", false),
                WhisperSpeechEngineTest.controller(blank).transcribe(WhisperSpeechEngineTest.wav()),
                "Pusty tekst nie dał speechDetected=false"
            );
        } finally {
            blank.stop(0);
        }
    }

    @Test
    void throwsServiceUnavailableOnServerError() throws IOException {
        final HttpServer fail = WhisperSpeechEngineTest.stub(500, "err", new AtomicReference<>());
        try {
            Assertions.assertThrows(
                ServiceUnavailable.class,
                () -> WhisperSpeechEngineTest.controller(fail).transcribe(
                    WhisperSpeechEngineTest.wav()
                ),
                "Błąd 500 nie rzucił ServiceUnavailable"
            );
        } finally {
            fail.stop(0);
        }
    }

    private static SpeechController controller(final HttpServer server) {
        return new SpeechController(
            new WhisperSpeechEngine(
                new WhisperSpeechEngine.Settings(
                    String.format("http://127.0.0.1:%d", server.getAddress().getPort()),
                    Duration.ofSeconds(5), "winda"
                )
            )
        );
    }

    private static MockHttpServletRequest wav() {
        final MockHttpServletRequest req = new MockHttpServletRequest();
        req.setContent(new byte[] {1});
        return req;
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
