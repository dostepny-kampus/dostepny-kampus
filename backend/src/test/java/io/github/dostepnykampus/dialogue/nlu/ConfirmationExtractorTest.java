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
 * Testy rozpoznawania potwierdzeń frazowych ({@link ConfirmationExtractor}).
 *
 * @since 0.1.0
 */
final class ConfirmationExtractorTest {

    @Test
    void recognizesPhrasalConfirmationsWhileIgnoringDefectNegations() {
        final ConfirmationExtractor extractor = new ConfirmationExtractor();
        final SlotResolution<Confirmation> yes = new SlotResolution.Confident<>(
            new SlotResolution.Candidate<>(Confirmation.YES, 1.0d)
        );
        final SlotResolution<Confirmation> negative = new SlotResolution.Confident<>(
            new SlotResolution.Candidate<>(Confirmation.NO, 1.0d)
        );
        Assertions.assertEquals(
            List.of(
                yes, yes, yes,
                negative, negative, negative,
                new SlotResolution.Missing<>(),
                new SlotResolution.Missing<>()
            ),
            List.of(
                extractor.extract("tak"),
                extractor.extract("tak wyslij"),
                extractor.extract(new SpeechNormalizer("proszę zgadza się").normalized()),
                extractor.extract("nie"),
                extractor.extract("nie dziekuje"),
                extractor.extract("nie to schody"),
                extractor.extract("nie dziala winda"),
                extractor.extract("przy wejsciu do c 13 nie dziala winda")
            ),
            "Ekstraktor powinien odróżnić potwierdzenie i odmowę od opisu usterki"
        );
    }
}
