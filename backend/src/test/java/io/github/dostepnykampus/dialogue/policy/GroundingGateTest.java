/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.policy;

import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.emotion.EmotionSignal;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.nlu.UtteranceParser;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy 3-strefowego ugruntowania i pamięci tonu emocji ({@link GroundingGate}).
 *
 * @since 0.1.0
 */
final class GroundingGateTest {

    /** Parser używany do przygotowania danych testowych. */
    private static final UtteranceParser PARSER = new UtteranceParser(
        Set.of("A-1", "C-13", "D-21")
    );

    /** Badana bramka ugruntowania. */
    private static final GroundingGate GATE = new GroundingGate();

    @Test
    void enforcesGroundingZonesDisambiguationFallbackAndToneMemory() {
        final DialogSession fresh = new DialogSession(
            UUID.fromString("55555555-5555-5555-5555-555555555555"), ""
        );
        final EmotionSignal neutral = new EmotionSignal(ResponseTone.NEUTRAL, false, false);
        final TurnDecision miss = GroundingGateTest.hit(fresh, "Pokaż C-13", 0.44d, neutral);
        Assertions.assertEquals(
            List.of(
                DialogState.REPAIR,
                DialogState.FALLBACK,
                DialogState.CONFIRMING_SLOT,
                DialogState.CONFIRMING_SLOT,
                "C-13",
                List.of("C-13", "D-21"),
                List.of("329", "330"),
                List.of("ENTRANCE", "VERTICAL"),
                true,
                ResponseTone.CALM,
                ResponseTone.REASSURING,
                ResponseTone.NEUTRAL
            ),
            List.of(
                miss.state(),
                GroundingGateTest.hit(miss.session(), "Dzień dobry", 0.90d, neutral).state(),
                GroundingGateTest.hit(fresh, "Pokaż C-13", 0.45d, neutral).state(),
                GroundingGateTest.hit(fresh, "Pokaż C-13", 0.79d, neutral).state(),
                GroundingGateTest.hit(fresh, "Idę do serowec", 0.90d, neutral).target(),
                GroundingGateTest.hit(fresh, "C-13 albo D-21", 0.90d, neutral).chips(),
                GroundingGateTest.hit(fresh, "Sala 329 albo sala 330", 0.90d, neutral).chips(),
                GroundingGateTest.hit(fresh, "Drzwi i winda w C-13", 0.90d, neutral).chips(),
                GroundingGateTest.GATE.intercept(
                    fresh,
                    new TurnInput(
                        GroundingGateTest.PARSER.parse("Pokaż C-13"), neutral, 0.80d, false
                    ),
                    ResponseTone.NEUTRAL
                ).isEmpty(),
                GroundingGateTest.GATE.tone(fresh.withTone(ResponseTone.CALM.name()), neutral),
                GroundingGateTest.GATE.tone(
                    fresh, new EmotionSignal(ResponseTone.REASSURING, false, false)
                ),
                GroundingGateTest.GATE.tone(fresh, neutral)
            ),
            "Bramka powinna obsłużyć 3 strefy pewności, wybór, przełączenie V4 i pamięć tonu"
        );
    }

    private static TurnDecision hit(
        final DialogSession session, final String text,
        final double confidence, final EmotionSignal signal
    ) {
        return GroundingGateTest.GATE.intercept(
            session,
            new TurnInput(GroundingGateTest.PARSER.parse(text), signal, confidence, false),
            signal.tone()
        ).orElseThrow();
    }
}
