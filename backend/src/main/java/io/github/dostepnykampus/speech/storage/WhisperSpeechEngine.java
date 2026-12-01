/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.storage;

import io.github.dostepnykampus.speech.domain.SpeechEngine;
import java.time.Duration;
import java.util.Optional;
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
import tools.jackson.databind.JsonNode;

/** Adapter {@link SpeechEngine} nad {@code whisper-server} ({@code POST /inference}). @since 0.1.0 */
@Component
@EnableConfigurationProperties(WhisperSpeechEngine.Settings.class)
public final class WhisperSpeechEngine implements SpeechEngine {

    /** Ustawienia połączenia z usługą mowy. */
    private final Settings settings;
    /** Klient HTTP z limitem czasu odpowiedzi. */
    private final RestClient client;
    /**
     * Tworzy adapter z limitem czasu.
     * @param settings Ustawienia usługi mowy
     */
    public WhisperSpeechEngine(final Settings settings) {
        this.settings = settings;
        final SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(settings.timeout());
        factory.setReadTimeout(settings.timeout());
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public Optional<String> transcribe(final byte[] wav) {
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
        try {
            final JsonNode reply = this.client.post()
                .uri(this.settings.url().concat("/inference"))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body).retrieve().body(JsonNode.class);
            final String text = reply == null ? "" : reply.path("text").asString("").trim();
            return text.isEmpty() ? Optional.empty() : Optional.of(text);
        } catch (final RestClientException ex) {
            throw new SpeechEngine.Unavailable("Usługa rozpoznawania mowy jest niedostępna", ex);
        }
    }

    /** Ustawienia połączenia {@code dk.speech}. @since 0.1.0 */
    @ConfigurationProperties("dk.speech")
    public record Settings(String url, Duration timeout, String prompt) {
    }
}
