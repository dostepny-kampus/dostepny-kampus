/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import io.github.dostepnykampus.dialogue.domain.SlotResolution;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy rozpoznawania grup barier z najdłuższym dopasowaniem ({@link BarrierGroupExtractor}).
 *
 * @since 0.1.0
 */
final class BarrierGroupExtractorTest {

    @Test
    void extractsSingleLongestPhraseStandaloneOtherAndAmbiguousGroups() {
        final BarrierGroupExtractor extractor = new BarrierGroupExtractor();
        Assertions.assertEquals(
            List.of(
                new SlotResolution.Confident<>(
                    new SlotResolution.Candidate<>(BarrierGroupTag.VERTICAL, 1.0d)
                ),
                new SlotResolution.Confident<>(
                    new SlotResolution.Candidate<>(BarrierGroupTag.ENTRANCE, 1.0d)
                ),
                new SlotResolution.Confident<>(
                    new SlotResolution.Candidate<>(BarrierGroupTag.ENTRANCE, 1.0d)
                ),
                new SlotResolution.Confident<>(
                    new SlotResolution.Candidate<>(BarrierGroupTag.VERTICAL, 1.0d)
                ),
                new SlotResolution.Confident<>(
                    new SlotResolution.Candidate<>(BarrierGroupTag.OTHER, 1.0d)
                ),
                new SlotResolution.Ambiguous<>(
                    List.of(
                        new SlotResolution.Candidate<>(BarrierGroupTag.ENTRANCE, 0.7d),
                        new SlotResolution.Candidate<>(BarrierGroupTag.VERTICAL, 0.7d)
                    )
                ),
                new SlotResolution.Missing<>(),
                new SlotResolution.Missing<>()
            ),
            List.of(
                extractor.extract("nie dziala winda"),
                extractor.extract("schody przy wejsciu"),
                extractor.extract("strome schody przy wejsciu"),
                extractor.extract("zepsute schody"),
                extractor.extract("inna bariera"),
                extractor.extract("drzwi i winda"),
                extractor.extract(""),
                extractor.extract("szukam sali 329")
            ),
            "Ekstraktor powinien rozpoznać pojedynczą grupę, frazę dłuższą, inne i niejednoznaczność"
        );
    }
}
