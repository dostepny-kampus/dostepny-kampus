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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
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
    void forwardsVerboseJsonWithPromptAndReadsConfidence() throws IOException {
        final AtomicReference<String> seen = new AtomicReference<>("");
        Assertions.assertEquals(
            List.of(
                new AsrOutcome.Transcribed("winda", Math.exp(-0.2d), 0.1d),
                true, true, true
            ),
            List.of(
                WhisperSpeechEngineTest.outcome(
                    200,
                    String.join(
                        "", "{\"text\":\" winda \",\"segments\":[{\"avg_logprob\":-0.2,",
                        "\"no_speech_prob\":0.1}]}"
                    ),
                    seen
                ),
                seen.get().contains("name=\"language\""),
                seen.get().contains("name=\"prompt\""),
                seen.get().contains("verbose_json")
            ),
            "Adapter nie przekazał verbose_json/prompt albo nie przeliczył pewności"
        );
    }

    @Test
    void returnsNoSpeechOnHighNoSpeechProbAndHallucination() throws IOException {
        Assertions.assertEquals(
            List.of(TranscriptionResponse.Silent.of(), TranscriptionResponse.Silent.of()),
            List.of(
                WhisperSpeechEngineTest.controllerCall(
                    200,
                    String.join(
                        "", "{\"text\":\"szum\",\"segments\":[{\"avg_logprob\":-0.1,",
                        "\"no_speech_prob\":0.8}]}"
                    )
                ),
                WhisperSpeechEngineTest.controllerCall(200, "{\"text\":\"Dziękuję.\"}")
            ),
            "Wysokie no_speech_prob albo halucynacja nie dały speechDetected=false"
        );
    }

    @Test
    void throwsServiceUnavailableOnServerError() {
        Assertions.assertThrows(
            ServiceUnavailable.class,
            () -> WhisperSpeechEngineTest.controllerCall(500, "err"),
            "Błąd 500 nie rzucił ServiceUnavailable"
        );
    }

    @Test
    void rejectsConcurrentCallBeyondSemaphoreLimit() throws Exception {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final HttpServer srv = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0
        );
        srv.setExecutor(Executors.newFixedThreadPool(2));
        srv.createContext(
            "/inference",
            exchange -> {
                entered.countDown();
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (final InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                final byte[] out = "{\"text\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, out.length);
                exchange.getResponseBody().write(out);
                exchange.close();
            }
        );
        srv.start();
        try {
            final WhisperSpeechEngine engine = new WhisperSpeechEngine(
                new WhisperSpeechEngine.Settings(
                    String.format("http://127.0.0.1:%d", srv.getAddress().getPort()),
                    Duration.ofSeconds(5), "winda", 1
                )
            );
            final byte[] wav = new WavSample(32_000, 64).bytes();
            final AtomicReference<AsrOutcome> first = new AtomicReference<>();
            final Thread worker = Thread.ofVirtual().start(() -> first.set(engine.transcribe(wav)));
            entered.await(5, TimeUnit.SECONDS);
            final AsrOutcome second = engine.transcribe(wav);
            release.countDown();
            worker.join(5_000L);
            Assertions.assertEquals(
                List.of(true, true),
                List.of(
                    first.get() instanceof AsrOutcome.Transcribed,
                    second instanceof AsrOutcome.Unavailable
                ),
                "Drugie równoległe wywołanie ponad limit powinno od razu zwrócić Unavailable"
            );
        } finally {
            srv.stop(0);
        }
    }

    private static AsrOutcome outcome(
        final int status, final String reply, final AtomicReference<String> seen
    ) throws IOException {
        final HttpServer srv = WhisperSpeechEngineTest.server(status, reply, seen);
        try {
            return WhisperSpeechEngineTest.engine(srv)
                .transcribe(new WavSample(32_000, 64).bytes());
        } finally {
            srv.stop(0);
        }
    }

    private static TranscriptionResponse controllerCall(
        final int status, final String reply
    ) throws IOException {
        final HttpServer srv = WhisperSpeechEngineTest.server(
            status, reply, new AtomicReference<>()
        );
        try {
            final MockHttpServletRequest req = new MockHttpServletRequest();
            req.setContent(new WavSample(32_000, 64).bytes());
            return new SpeechController(
                new SpeechService(WhisperSpeechEngineTest.engine(srv))
            ).transcribe(req);
        } finally {
            srv.stop(0);
        }
    }

    private static WhisperSpeechEngine engine(final HttpServer srv) {
        return new WhisperSpeechEngine(
            new WhisperSpeechEngine.Settings(
                String.format("http://127.0.0.1:%d", srv.getAddress().getPort()),
                Duration.ofSeconds(5), "winda", 2
            )
        );
    }

    private static HttpServer server(
        final int status, final String reply, final AtomicReference<String> seen
    ) throws IOException {
        final HttpServer srv = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0
        );
        srv.createContext(
            "/inference",
            exchange -> {
                seen.set(
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
                );
                final byte[] out = reply.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, out.length);
                exchange.getResponseBody().write(out);
                exchange.close();
            }
        );
        srv.start();
        return srv;
    }
}
