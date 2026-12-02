/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlg;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy normalizacji komunikatów do syntezy mowy ({@link TtsTextNormalizer}).
 *
 * @since 0.1.0
 */
final class TtsTextNormalizerTest {

    @Test
    void expandsBuildingSymbolsAbbreviationsRomanNumeralsAndFloors() {
        Assertions.assertEquals(
            List.of(
                "budynek ce trzynaście, numer 329, godzina 10",
                "Biuro Obsługi Klienta Politechnika Wrocławska, toaleta w a jeden",
                "de dwadzieścia jeden i el dwadzieścia, ulica, aleja, plac",
                "drugie piętro, czwarte wejście, piętro minus jeden, parter"
            ),
            List.of(
                new TtsTextNormalizer("bud. C-13, nr 329, godz. 10").spoken(),
                new TtsTextNormalizer("BOK PWr, WC w A-1").spoken(),
                new TtsTextNormalizer("D-21 i L-20, ul., al., pl.").spoken(),
                new TtsTextNormalizer("II piętro, IV wejście, piętro -1, piętro 0").spoken()
            ),
            "Normalizator TTS powinien rozwinąć symbole budynków, skróty, liczby rzymskie i piętra"
        );
    }

    @Test
    void declinesPolishLengthUnitsAcrossAllGrammaticalForms() {
        Assertions.assertEquals(
            List.of(
                "1 metr, 2 metry, 4 metry, 5 metrów, 12 metrów, 14 metrów, 22 metry",
                "1 centymetr, 3 centymetry, 80 centymetrów"
            ),
            List.of(
                new TtsTextNormalizer("1 m, 2 m, 4 m, 5 m, 12 m, 14 m, 22 m").spoken(),
                new TtsTextNormalizer("1 cm, 3 cm, 80 cm").spoken()
            ),
            "Normalizator TTS powinien poprawnie odmieniać metry i centymetry po polsku"
        );
    }
}
