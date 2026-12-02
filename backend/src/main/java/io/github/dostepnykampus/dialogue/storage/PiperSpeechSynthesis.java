/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.storage;

import io.github.dostepnykampus.dialogue.domain.SpeechSynthesis;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Adapter HTTP {@link SpeechSynthesis} korzystający z lokalnego modelu Piper
 * ({@code POST /tts}) w kontenerze {@code infra/nlp}; niedostępność usługi zwraca
 * pustą tablicę bajtów, aby rozmowa mogła trwać dalej.
 *
 * <p>Wymagania: US4.2, NFR-42, NFR-57</p>
 *
 * @since 0.1.0
 */
@Component
public final class PiperSpeechSynthesis implements SpeechSynthesis {

    /** Ustawienia połączenia z usługą NLP. */
    private final NlpSettings settings;

    /** Klient HTTP z limitem czasu odpowiedzi dla syntezy mowy. */
    private final RestClient client;

    /**
     * Tworzy adapter syntezy mowy z konfiguracji aplikacji.
     *
     * @param settings Ustawienia usługi NLP
     */
    @Autowired
    public PiperSpeechSynthesis(final NlpSettings settings) {
        this(settings, PiperSpeechSynthesis.http(settings.ttsTimeout()));
    }

    private PiperSpeechSynthesis(final NlpSettings settings, final RestClient client) {
        this.settings = settings;
        this.client = client;
    }

    @Override
    public byte[] synthesize(final String text) {
        byte[] result = new byte[0];
        if (!this.settings.url().isBlank() && !text.isBlank()) {
            try {
                result = Objects.requireNonNullElseGet(
                    this.client.post()
                        .uri(this.settings.url().concat("/tts"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("text", text))
                        .retrieve()
                        .body(byte[].class),
                    () -> new byte[0]
                );
            } catch (final RestClientException ignored) {
                result = new byte[0];
            }
        }
        return result;
    }

    private static RestClient http(final Duration timeout) {
        final SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return RestClient.builder().requestFactory(factory).build();
    }
}
