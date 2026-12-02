/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.domain;

import io.github.dostepnykampus.speech.api.AsrOutcome;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy oceny transkrypcji, progu ciszy i halucynacji ({@link TranscriptAssessment}).
 *
 * @since 0.1.0
 */
final class TranscriptAssessmentTest {

    @Test
    void computesConfidenceClampedAndKeepsSpeechAtThreshold() {
        Assertions.assertEquals(
            List.of(
                new AsrOutcome.Transcribed("Winda w C-13", Math.exp(-0.2d), 0.65d),
                new AsrOutcome.Transcribed("Wejście A-1", 1.0d, 0.5d),
                new AsrOutcome.Transcribed("Sala 329", 1.0d, 0.0d)
            ),
            List.of(
                new TranscriptAssessment(
                    "  Winda w C-13  ",
                    List.of(new TranscriptAssessment.Segment(-0.2d, 0.65d))
                ).outcome(),
                new TranscriptAssessment(
                    "Wejście A-1",
                    List.of(
                        new TranscriptAssessment.Segment(0.5d, 0.25d),
                        new TranscriptAssessment.Segment(0.5d, 0.75d)
                    )
                ).outcome(),
                new TranscriptAssessment("Sala 329", List.of()).outcome()
            ),
            "Ocena transkrypcji powinna policzyć pewność z avg_logprob i przyjąć granicę 0.65"
        );
    }

    @Test
    void turnsBlankHighNoSpeechAndHallucinationsIntoSilence() {
        Assertions.assertEquals(
            List.of(
                new AsrOutcome.Silence(),
                new AsrOutcome.Silence(),
                new AsrOutcome.Silence(),
                new AsrOutcome.Silence()
            ),
            List.of(
                new TranscriptAssessment("   ", List.of()).outcome(),
                new TranscriptAssessment(
                    "Szum", List.of(new TranscriptAssessment.Segment(-0.1d, 0.66d))
                ).outcome(),
                new TranscriptAssessment("Dziękuję za uwagę...", List.of()).outcome(),
                new TranscriptAssessment("...", List.of()).outcome()
            ),
            "Cisza, próg no_speech_prob > 0.65 i halucynacje powinny dać Silence"
        );
    }
}
