/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.storage;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.dostepnykampus.speech.api.AsrOutcome;
import io.github.dostepnykampus.speech.domain.SpeechEngine;
import io.github.dostepnykampus.speech.domain.TranscriptAssessment;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Adapter {@link SpeechEngine} nad {@code whisper-server} ({@code POST /inference}) z formatem
 * {@code verbose_json} i limitem równoległych wywołań.
 *
 * <p>Wymagania: US4, BR-8, NFR-44, NFR-57</p>
 *
 * @since 0.1.0
 */
@Component
@EnableConfigurationProperties(WhisperSpeechEngine.Settings.class)
public final class WhisperSpeechEngine implements SpeechEngine {

    /** Ustawienia połączenia z usługą mowy. */
    private final Settings settings;

    /** Klient HTTP z limitem czasu odpowiedzi. */
    private final RestClient client;

    /** Limit równoległych wywołań usługi mowy. */
    private final Semaphore permits;

    /**
     * Tworzy adapter z klientem HTTP i limitem równoległych żądań.
     *
     * @param settings Ustawienia usługi mowy
     */
    @Autowired
    public WhisperSpeechEngine(final Settings settings) {
        this(
            settings,
            WhisperSpeechEngine.http(settings),
            new Semaphore(Math.max(1, settings.maxConcurrent()))
        );
    }

    private WhisperSpeechEngine(
        final Settings settings, final RestClient client, final Semaphore permits
    ) {
        this.settings = settings;
        this.client = client;
        this.permits = permits;
    }

    @Override
    public AsrOutcome transcribe(final byte[] wav) {
        final AsrOutcome result;
        if (this.permits.tryAcquire()) {
            try {
                result = this.call(wav);
            } finally {
                this.permits.release();
            }
        } else {
            result = new AsrOutcome.Unavailable("Usługa rozpoznawania mowy jest chwilowo zajęta");
        }
        return result;
    }

    private AsrOutcome call(final byte[] wav) {
        final MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        final HttpHeaders part = new HttpHeaders();
        part.setContentType(MediaType.parseMediaType("audio/wav"));
        part.setContentDispositionFormData("file", "audio.wav");
        body.add("file", new HttpEntity<>(new ByteArrayResource(wav), part));
        body.add("language", "pl");
        body.add("response_format", "verbose_json");
        if (!this.settings.prompt().isBlank()) {
            body.add("prompt", this.settings.prompt());
        }
        AsrOutcome result;
        try {
            result = WhisperSpeechEngine.assess(
                this.client.post()
                    .uri(this.settings.url().concat("/inference"))
                    .contentType(MediaType.MULTIPART_FORM_DATA).body(body)
                    .retrieve().body(Reply.class)
            );
        } catch (final RestClientException ex) {
            result = new AsrOutcome.Unavailable("Usługa rozpoznawania mowy jest niedostępna");
        }
        return result;
    }

    private static AsrOutcome assess(final @Nullable Reply reply) {
        final AsrOutcome result;
        if (reply == null) {
            result = new AsrOutcome.Silence();
        } else {
            result = new TranscriptAssessment(
                Objects.requireNonNullElse(reply.text(), ""),
                Objects.requireNonNullElse(reply.segments(), List.<SegmentJson>of()).stream()
                    .map(WhisperSpeechEngine::segment)
                    .toList()
            ).outcome();
        }
        return result;
    }

    private static TranscriptAssessment.Segment segment(final SegmentJson item) {
        return new TranscriptAssessment.Segment(item.avgLogProb(), item.noSpeechProb());
    }

    private static RestClient http(final Settings settings) {
        final SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(settings.timeout());
        factory.setReadTimeout(settings.timeout());
        return RestClient.builder().requestFactory(factory).build();
    }

    /**
     * Odpowiedź {@code verbose_json} z {@code whisper-server}.
     *
     * @param text Rozpoznany tekst
     * @param segments Segmenty z metrykami pewności i ciszy
     * @since 0.1.0
     */
    private record Reply(@Nullable String text, @Nullable List<SegmentJson> segments) { }

    /**
     * Pojedynczy segment z odpowiedzi {@code verbose_json}.
     *
     * @param avgLogProb Logarytm prawdopodobieństwa tokenów
     * @param noSpeechProb Prawdopodobieństwo braku mowy
     * @since 0.1.0
     */
    private record SegmentJson(
        @JsonProperty("avg_logprob") double avgLogProb,
        @JsonProperty("no_speech_prob") double noSpeechProb
    ) { }

    /**
     * Ustawienia połączenia {@code dk.speech}.
     *
     * @param url Bazowy adres usługi mowy
     * @param timeout Limit czasu połączenia i odczytu
     * @param prompt Podpowiedź słownictwa dla Whispera
     * @param maxConcurrent Maksymalna liczba równoległych żądań do usługi mowy
     * @since 0.1.0
     */
    @ConfigurationProperties("dk.speech")
    public record Settings(String url, Duration timeout, String prompt, int maxConcurrent) { }
}
