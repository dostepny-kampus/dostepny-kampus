/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import io.github.dostepnykampus.dialogue.domain.SpeechSynthesis;
import io.github.dostepnykampus.dialogue.emotion.EmotionDetector;
import io.github.dostepnykampus.dialogue.emotion.RuleEmotionDetector;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Domyślna konfiguracja portów detekcji emocji i syntezy mowy modułu dialogu.
 *
 * <p>Wymagania: US4.2, NFR-42</p>
 *
 * @since 0.1.0
 */
@Configuration(proxyBeanMethods = false)
public final class DialogueConfiguration {

    /**
     * Tworzy konfigurację; konstruktor wywołuje Spring przez refleksję.
     */
    private DialogueConfiguration() {
    }

    /**
     * Dostarcza deterministyczny detektor emocji, gdy nie zarejestrowano adaptera zdalnego.
     *
     * @return Domyślny detektor emocji
     */
    @Bean
    @ConditionalOnMissingBean
    static EmotionDetector emotionDetector() {
        return new RuleEmotionDetector()::detect;
    }

    /**
     * Dostarcza pusty syntezator mowy, gdy kontener syntezy nie jest podłączony.
     *
     * @return Domyślny port syntezy zwracający pustą tablicę bajtów
     */
    @Bean
    @ConditionalOnMissingBean
    static SpeechSynthesis speechSynthesis() {
        return text -> new byte[0];
    }
}
