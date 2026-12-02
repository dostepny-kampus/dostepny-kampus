/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.storage;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Ustawienia opcjonalnej lokalnej usługi NLP i syntezy mowy ({@code dk.nlp}):
 * adres bazowy oraz limity czasu dla detekcji emocji i syntezy Piper.
 *
 * <p>Wymagania: US4.2, NFR-42, NFR-57</p>
 *
 * @param url Adres bazowy kontenera {@code infra/nlp} albo pusty napis, gdy usługa wyłączona
 * @param emotionTimeout Maksymalny czas oczekiwania na odpowiedź {@code POST /emotion}
 * @param ttsTimeout Maksymalny czas oczekiwania na odpowiedź {@code POST /tts}
 * @since 0.1.0
 */
@ConfigurationProperties("dk.nlp")
public record NlpSettings(String url, Duration emotionTimeout, Duration ttsTimeout) {
}
