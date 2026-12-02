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
 * Testy rozpoznawania symbolu budynku i aliasów ({@link BuildingExtractor}).
 *
 * @since 0.1.0
 */
final class BuildingExtractorTest {

    @Test
    void extractsExactAliasesFuzzyAndAmbiguousBuildings() {
        final BuildingExtractor extractor = new BuildingExtractor(
            Set.of("A-1", "C-13", "C-15", "D-21")
        );
        Assertions.assertEquals(
            List.of(
                new SlotResolution.Confident<>(new SlotResolution.Candidate<>("C-13", 1.0d)),
                new SlotResolution.Confident<>(new SlotResolution.Candidate<>("C-13", 1.0d)),
                new SlotResolution.Confident<>(new SlotResolution.Candidate<>("A-1", 1.0d)),
                new SlotResolution.Ambiguous<>(
                    List.of(
                        new SlotResolution.Candidate<>("C-13", 1.0d),
                        new SlotResolution.Candidate<>("D-21", 1.0d)
                    )
                ),
                new SlotResolution.Uncertain<>(new SlotResolution.Candidate<>("C-13", 0.65d)),
                new SlotResolution.Uncertain<>(new SlotResolution.Candidate<>("D-21", 0.65d)),
                new SlotResolution.Uncertain<>(new SlotResolution.Candidate<>("D-21", 0.65d)),
                new SlotResolution.Ambiguous<>(
                    List.of(
                        new SlotResolution.Candidate<>("C-13", 0.65d),
                        new SlotResolution.Candidate<>("C-15", 0.65d)
                    )
                ),
                new SlotResolution.Missing<>()
            ),
            List.of(
                extractor.extract("wejscie do c 13"),
                extractor.extract("gdzie jest serowiec"),
                extractor.extract("winda w gmach glowny"),
                extractor.extract("c 13 albo d21"),
                extractor.extract("ide do serowec"),
                extractor.extract("blisko bibliotecha"),
                extractor.extract("budynek d 22"),
                extractor.extract("budynek c 14"),
                extractor.extract("kort albo b 99 i seroxec")
            ),
            "Ekstraktor powinien rozpoznać symbole, aliasy, literówki i niejednoznaczność"
        );
    }
}
