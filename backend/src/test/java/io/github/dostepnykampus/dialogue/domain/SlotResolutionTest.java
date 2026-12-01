/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Wybór rozpoznanej wartości spośród proponowanych odpowiedzi.
 *
 * @since 0.1.0
 */
final class SlotResolutionTest {

    @Test
    void acceptsOnlyAnOfferedValue() {
        final SlotResolution.Candidate<String> first = new SlotResolution.Candidate<>("C-3", 0.6);
        final SlotResolution.Candidate<String> next = new SlotResolution.Candidate<>("C-13", 0.5);
        final SlotResolution.Ambiguous<String> choice = new SlotResolution.Ambiguous<>(
            List.of(first, next)
        );
        Assertions.assertEquals(
            List.of(Optional.of(next), Optional.empty()),
            List.of(choice.choose("C-13"), choice.choose("C-4")),
            "Wybór powinien pasować do proponowanej wartości"
        );
    }

    @Test
    void preservesTheOfferedValuesAfterInputChanges() {
        final List<SlotResolution.Candidate<String>> input = new ArrayList<>(
            List.of(
                new SlotResolution.Candidate<>("C-3", 0.6),
                new SlotResolution.Candidate<>("C-13", 0.5)
            )
        );
        final SlotResolution.Ambiguous<String> choice = new SlotResolution.Ambiguous<>(input);
        input.clear();
        Assertions.assertEquals(
            List.of("C-3", "C-13"),
            choice.candidates().stream().map(SlotResolution.Candidate::value).toList(),
            "Kolejność i wartości propozycji powinny zostać utrwalone"
        );
    }

    @Test
    void rejectsChoiceWithOneDistinctValue() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new SlotResolution.Ambiguous<>(
                List.of(
                    new SlotResolution.Candidate<>("C-3", 0.6),
                    new SlotResolution.Candidate<>("C-3", 0.5)
                )
            ),
            "Warianty opisujące tę samą wartość nie tworzą wyboru"
        );
    }

    @Test
    void requiresAtLeastTwoCandidates() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new SlotResolution.Ambiguous<>(List.of(new SlotResolution.Candidate<>("C-3", 1))),
            "Jeden kandydat nie tworzy wyboru"
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, 1.01, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidConfidence(final double value) {
        Assertions.assertThrows(
            IllegalArgumentException.class, () -> new SlotResolution.Candidate<>("C-3", value),
            "Pewność powinna być skończoną liczbą z przedziału od zera do jednego"
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, 1})
    void acceptsConfidenceAtBothEndsOfTheScale(final double value) {
        Assertions.assertEquals(
            value, new SlotResolution.Candidate<>("C-3", value).confidence(),
            "Granice skali pewności powinny być dostępne"
        );
    }
}
