/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.storage;

import io.github.dostepnykampus.dialogue.emotion.EmotionDetector;
import io.github.dostepnykampus.dialogue.emotion.EmotionSignal;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.emotion.RuleEmotionDetector;
import java.time.Duration;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Adapter HTTP {@link EmotionDetector} łączący lokalny model Visegrad Emotion RoBERTa
 * ({@code POST /emotion}) z regułami ironii i automatycznym powrotem do {@link RuleEmotionDetector}
 * przy błędzie lub przekroczeniu krótkiego limitu czasu.
 *
 * <p>Wymagania: US4.2, NFR-42, NFR-57</p>
 *
 * @since 0.1.0
 */
@Component
@EnableConfigurationProperties(NlpSettings.class)
public final class RemoteEmotionDetector implements EmotionDetector {

    /** Ustawienia połączenia z usługą NLP. */
    private final NlpSettings settings;

    /** Klient HTTP z krótkim limitem czasu odpowiedzi. */
    private final RestClient client;

    /** Deterministyczny detektor awaryjny oraz strażnik ironii. */
    private final RuleEmotionDetector fallback;

    /**
     * Tworzy adapter detekcji emocji z konfiguracji aplikacji.
     *
     * @param settings Ustawienia usługi NLP
     */
    @Autowired
    public RemoteEmotionDetector(final NlpSettings settings) {
        this(
            settings,
            RemoteEmotionDetector.http(settings.emotionTimeout()),
            new RuleEmotionDetector()
        );
    }

    private RemoteEmotionDetector(
        final NlpSettings settings, final RestClient client, final RuleEmotionDetector fallback
    ) {
        this.settings = settings;
        this.client = client;
        this.fallback = fallback;
    }

    @Override
    public EmotionSignal detect(final String text) {
        final EmotionSignal rules = this.fallback.detect(text);
        final EmotionSignal result;
        if (rules.ironic() || this.settings.url().isBlank() || text.isBlank()) {
            result = rules;
        } else {
            result = this.callRemote(text, rules);
        }
        return result;
    }

    private EmotionSignal callRemote(final String text, final EmotionSignal rules) {
        EmotionSignal result = rules;
        try {
            final RemoteEmotionDetector.Reply body = this.client.post()
                .uri(this.settings.url().concat("/emotion"))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("text", text))
                .retrieve()
                .body(RemoteEmotionDetector.Reply.class);
            if (body != null && body.tone() != null) {
                final ResponseTone tone = RemoteEmotionDetector.parseTone(
                    body.tone(), rules.tone()
                );
                result = new EmotionSignal(tone, tone == ResponseTone.CALM, false);
            }
        } catch (final RestClientException ignored) {
            result = rules;
        }
        return result;
    }

    private static ResponseTone parseTone(final String raw, final ResponseTone backup) {
        ResponseTone result;
        try {
            result = ResponseTone.valueOf(raw);
        } catch (final IllegalArgumentException ignored) {
            result = backup;
        }
        return result;
    }

    private static RestClient http(final Duration timeout) {
        final SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return RestClient.builder().requestFactory(factory).build();
    }

    /**
     * Odpowiedź JSON punktu {@code POST /emotion} kontenera NLP.
     *
     * @param tone Dobrany ton odpowiedzi
     * @since 0.1.0
     */
    private record Reply(@Nullable String tone) {
    }
}
