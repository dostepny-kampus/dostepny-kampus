/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech;

import com.sun.net.httpserver.HttpServer;
import io.github.dostepnykampus.shared.error.InvalidInput;
import io.github.dostepnykampus.shared.error.TooLargeBody;
import io.github.dostepnykampus.speech.application.SpeechService;
import io.github.dostepnykampus.speech.domain.SpeechEngine;
import io.github.dostepnykampus.speech.storage.WhisperSpeechEngine;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Testy {@link SpeechService} i {@link WhisperSpeechEngine} z atrapą {@code whisper-server}. */
final class WhisperSpeechEngineTest {

    @Test
    void forwardsPolishWavAndHandlesBlankAndErrors() throws IOException {
        final AtomicInteger code = new AtomicInteger(200);
        final AtomicReference<String> reply = new AtomicReference<>("{\"text\":\" winda \"}");
        final AtomicReference<String> seen = new AtomicReference<>("");
        final HttpServer server = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0
        );
        server.createContext("/inference", ex -> {
            seen.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            final byte[] out = reply.get().getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(code.get(), out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
        try {
            final String url = String.format("http://127.0.0.1:%d", server.getAddress().getPort());
            final SpeechService service = new SpeechService(
                new WhisperSpeechEngine(
                    new WhisperSpeechEngine.Settings(url, Duration.ofSeconds(5), "winda")
                )
            );
            Assertions.assertEquals(Optional.of("winda"), service.transcribe(wav()), "Tekst");
            Assertions.assertTrue(
                seen.get().contains("name=\"language\"") && seen.get().contains("name=\"prompt\""),
                "Język i podpowiedź"
            );
            reply.set("{\"text\":\" \"}");
            Assertions.assertEquals(Optional.empty(), service.transcribe(wav()), "Pusty tekst");
            code.set(500);
            Assertions.assertThrows(
                SpeechEngine.Unavailable.class, () -> service.transcribe(wav()), "500"
            );
            Assertions.assertThrows(InvalidInput.class, () -> service.transcribe(new byte[2]), "4");
            Assertions.assertThrows(
                TooLargeBody.class,
                () -> service.transcribe(new byte[SpeechService.MAX_BYTES + 1]), "413"
            );
        } finally {
            server.stop(0);
        }
    }

    static byte[] wav() {
        final byte[] wav = new byte[48];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, wav, 0, 4);
        System.arraycopy("WAVE".getBytes(StandardCharsets.US_ASCII), 0, wav, 8, 4);
        return wav;
    }
}
