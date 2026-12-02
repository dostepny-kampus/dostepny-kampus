/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import io.github.dostepnykampus.dialogue.domain.SlotResolution;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy wieloslotowej ekstrakcji encji ({@link EntityExtractor}).
 *
 * @since 0.1.0
 */
final class EntityExtractorTest {

    @Test
    void extractsMultipleSlotsSimultaneouslyFromNaturalPolishUtterances() {
        final EntityExtractor extractor = new EntityExtractor(Set.of("C-13", "D-21"));
        Assertions.assertEquals(
            List.of(
                new ExtractedSlots(
                    new SlotResolution.Confident<>(new SlotResolution.Candidate<>("C-13", 1.0d)),
                    new SlotResolution.Missing<>(),
                    new SlotResolution.Ambiguous<>(
                        List.of(
                            new SlotResolution.Candidate<>(BarrierGroupTag.ENTRANCE, 0.7d),
                            new SlotResolution.Candidate<>(BarrierGroupTag.VERTICAL, 0.7d)
                        )
                    ),
                    new SlotResolution.Missing<>()
                ),
                new ExtractedSlots(
                    new SlotResolution.Confident<>(new SlotResolution.Candidate<>("C-13", 1.0d)),
                    new SlotResolution.Confident<>(new SlotResolution.Candidate<>("329", 1.0d)),
                    new SlotResolution.Confident<>(
                        new SlotResolution.Candidate<>(BarrierGroupTag.VERTICAL, 1.0d)
                    ),
                    new SlotResolution.Missing<>()
                )
            ),
            List.of(
                extractor.extract("Przy wejściu do C-13 nie działa winda"),
                extractor.extract("Serowiec, sala trzysta dwadzieścia dziewięć, nie działa winda")
            ),
            "Wieloslotowy ekstraktor powinien rozpoznać budynek, salę i grupę barier jednocześnie"
        );
    }
}
