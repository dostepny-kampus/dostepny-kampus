/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.emotion;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy deterministycznego detektora emocji i ironii ({@link RuleEmotionDetector}).
 *
 * @since 0.1.0
 */
final class RuleEmotionDetectorTest {

    @Test
    void detectsNeutralIronyFrustrationAndReassuranceTones() {
        final RuleEmotionDetector detector = new RuleEmotionDetector();
        Assertions.assertEquals(
            List.of(
                new EmotionSignal(ResponseTone.NEUTRAL, false, false),
                new EmotionSignal(ResponseTone.NEUTRAL, false, false),
                new EmotionSignal(ResponseTone.CALM, true, true),
                new EmotionSignal(ResponseTone.CALM, true, false),
                new EmotionSignal(ResponseTone.REASSURING, false, false),
                new EmotionSignal(ResponseTone.NEUTRAL, false, false)
            ),
            List.of(
                detector.detect("Gdzie jest wejście do C-13?"),
                detector.detect("Super, dzięki za pomoc!"),
                detector.detect("Brawo, zamknięte drzwi i awaria windy!"),
                detector.detect("Ile można czekać, to jest koszmar!"),
                detector.detect("Pomocy, nie wiem jak dojść do windy."),
                detector.detect("")
            ),
            "Detektor powinien odróżnić ironię, frustrację, potrzebę wsparcia i ton neutralny"
        );
    }
}
