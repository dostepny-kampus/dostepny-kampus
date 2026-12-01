/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.web;

import com.sun.net.httpserver.HttpServer;
import io.github.dostepnykampus.shared.error.ServiceUnavailable;
import io.github.dostepnykampus.speech.WavSample;
import io.github.dostepnykampus.speech.api.AsrOutcome;
import io.github.dostepnykampus.speech.application.SpeechService;
import io.github.dostepnykampus.speech.storage.WhisperSpeechEngine;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Testy {@link SpeechController}, {@link SpeechService} i {@link WhisperSpeechEngine}
 * z atrapą {@code whisper-server}.
 *
 * @since 0.1.0
 */
final class WhisperSpeechEngineTest {

    @Test
    void forwardsPolishWavWithPromptAndReadsText() throws IOException {
        final AtomicReference<String> seen = new AtomicReference<>("");
        Assertions.assertEquals(
            List.of(TranscriptionResponse.Recognized.of("winda"), true, true),
            List.of(
                WhisperSpeechEngineTest.call(200, "{\"text\":\" winda \"}", seen),
                seen.get().contains("name=\"language\""),
                seen.get().contains("name=\"prompt\"")
            ),
            "Adapter nie przekazał języka/podpowiedzi albo nie odczytał tekstu"
        );
    }

    @Test
    void returnsNoSpeechOnBlankReply() throws IOException {
        Assertions.assertEquals(
            TranscriptionResponse.Silent.of(),
            WhisperSpeechEngineTest.call(200, "{\"text\":\" \"}", new AtomicReference<>()),
            "Pusty tekst nie dał speechDetected=false"
        );
    }

    @Test
    void throwsServiceUnavailableOnServerError() {
        Assertions.assertThrows(
            ServiceUnavailable.class,
            () -> WhisperSpeechEngineTest.call(500, "err", new AtomicReference<>()),
            "Błąd 500 nie rzucił ServiceUnavailable"
        );
    }

    @Test
    void rejectsBlankTranscribedOutcome() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new AsrOutcome.Transcribed("   ", 0.9d, 0.1d),
            "Pusty tekst w AsrOutcome.Transcribed powinien rzucić błąd"
        );
    }

    private static TranscriptionResponse call(
        final int status, final String reply, final AtomicReference<String> seen
    ) throws IOException {
        final HttpServer srv = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0
        );
        srv.createContext(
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
        srv.start();
        try {
            final MockHttpServletRequest req = new MockHttpServletRequest();
            req.setContent(new WavSample(32_000, 64).bytes());
            return new SpeechController(
                new SpeechService(
                    new WhisperSpeechEngine(
                        new WhisperSpeechEngine.Settings(
                            String.format("http://127.0.0.1:%d", srv.getAddress().getPort()),
                            Duration.ofSeconds(5), "winda"
                        )
                    )
                )
            ).transcribe(req);
        } finally {
            srv.stop(0);
        }
    }
}
