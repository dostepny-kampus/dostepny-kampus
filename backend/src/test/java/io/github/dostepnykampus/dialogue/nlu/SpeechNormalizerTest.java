/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy normalizacji polskich wypowiedzi i liczebników ASR ({@link SpeechNormalizer}).
 *
 * @since 0.1.0
 */
final class SpeechNormalizerTest {

    @Test
    void foldsDiacriticsStripsPunctuationAndPreservesNegativeSign() {
        Assertions.assertEquals(
            List.of("", "", "pietro -1 w budynku c 13", "sala 1.14", "zolte schody i prog"),
            List.of(
                new SpeechNormalizer("   ").normalized(),
                new SpeechNormalizer("...,!?").normalized(),
                new SpeechNormalizer("Piętro -1, w budynku C-13!").normalized(),
                new SpeechNormalizer("Sala 1.14.").normalized(),
                new SpeechNormalizer("Żółte schody — i próg?").normalized()
            ),
            "Normalizator powinien złożyć znaki polskie, usunąć interpunkcję i zachować minus"
        );
    }

    @Test
    void combinesPolishCardinalAndOrdinalNumerals() {
        Assertions.assertEquals(
            List.of(
                "sala 329 w c 13",
                "1215",
                "1 2 3 pietro",
                "0 2 3",
                "0 pietro",
                "pietro 0",
                "100 0",
                "wejscie 4"
            ),
            List.of(
                new SpeechNormalizer("Sala trzysta dwadzieścia dziewięć w C trzynaście")
                    .normalized(),
                new SpeechNormalizer("tysiąc dwieście piętnaście").normalized(),
                new SpeechNormalizer("pierwsze drugie trzecie piętro").normalized(),
                new SpeechNormalizer("zero dwa trzy").normalized(),
                new SpeechNormalizer("zero piętro").normalized(),
                new SpeechNormalizer("piętro zero").normalized(),
                new SpeechNormalizer("sto zero").normalized(),
                new SpeechNormalizer("wejście czwarte").normalized()
            ),
            "Normalizator powinien poprawnie złożyć liczebniki główne, porządkowe i rozdzielne"
        );
    }
}
