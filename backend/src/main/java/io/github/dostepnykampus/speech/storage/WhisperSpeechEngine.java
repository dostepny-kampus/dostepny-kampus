/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.storage;

import io.github.dostepnykampus.speech.api.AsrOutcome;
import io.github.dostepnykampus.speech.domain.SpeechEngine;
import java.time.Duration;
import java.util.Optional;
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
 * Adapter {@link SpeechEngine} nad {@code whisper-server} ({@code POST /inference}).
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

    /**
     * Tworzy adapter z klientem HTTP skonfigurowanym limitem czasu.
     *
     * @param settings Ustawienia usługi mowy
     */
    @Autowired
    public WhisperSpeechEngine(final Settings settings) {
        this(settings, WhisperSpeechEngine.http(settings));
    }

    private WhisperSpeechEngine(final Settings settings, final RestClient client) {
        this.settings = settings;
        this.client = client;
    }

    @Override
    public AsrOutcome transcribe(final byte[] wav) {
        final MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        final HttpHeaders part = new HttpHeaders();
        part.setContentType(MediaType.parseMediaType("audio/wav"));
        part.setContentDispositionFormData("file", "audio.wav");
        body.add("file", new HttpEntity<>(new ByteArrayResource(wav), part));
        body.add("language", "pl");
        body.add("response_format", "json");
        if (!this.settings.prompt().isBlank()) {
            body.add("prompt", this.settings.prompt());
        }
        AsrOutcome result;
        try {
            result = Optional.ofNullable(
                this.client.post()
                    .uri(this.settings.url().concat("/inference"))
                    .contentType(MediaType.MULTIPART_FORM_DATA).body(body)
                    .retrieve().body(Reply.class)
            ).map(Reply::text).map(String::trim).filter(text -> !text.isEmpty())
                .<AsrOutcome>map(text -> new AsrOutcome.Transcribed(text, 1.0d, 0.0d))
                .orElseGet(AsrOutcome.Silence::new);
        } catch (final RestClientException ex) {
            result = new AsrOutcome.Unavailable("Usługa rozpoznawania mowy jest niedostępna");
        }
        return result;
    }

    private static RestClient http(final Settings settings) {
        final SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(settings.timeout());
        factory.setReadTimeout(settings.timeout());
        return RestClient.builder().requestFactory(factory).build();
    }

    /**
     * Odpowiedź JSON z {@code whisper-server}.
     *
     * @param text Rozpoznany tekst
     * @since 0.1.0
     */
    private record Reply(@Nullable String text) {
    }

    /**
     * Ustawienia połączenia {@code dk.speech}.
     *
     * @param url Bazowy adres usługi mowy
     * @param timeout Limit czasu połączenia i odczytu
     * @param prompt Podpowiedź słownictwa dla Whispera
     * @since 0.1.0
     */
    @ConfigurationProperties("dk.speech")
    public record Settings(String url, Duration timeout, String prompt) {
    }
}
