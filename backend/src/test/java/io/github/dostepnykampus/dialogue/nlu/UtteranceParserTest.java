/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Testy korpusowe 11 intencji oraz metryk Precision, Recall i F1 ({@link UtteranceParser}).
 *
 * <p>Wymagania: US4.2, US4.3</p>
 *
 * @since 0.1.0
 */
final class UtteranceParserTest {

    /** Korpus 33 polskich wypowiedzi po 3 dla każdej z 11 intencji. */
    private static final List<Sample> CORPUS = UtteranceParserTest.loadCorpus();

    /** Parser skonfigurowany dla głównych budynków kampusu PWr. */
    private static final UtteranceParser PARSER = new UtteranceParser(
        Set.of("A-1", "C-13", "D-21", "L-1")
    );

    @ParameterizedTest
    @MethodSource("samples")
    void classifiesEveryCorpusUtteranceToExpectedIntent(final String text, final Intent expected) {
        Assertions.assertEquals(
            expected,
            UtteranceParserTest.PARSER.parse(text).intent(),
            "Klasyfikator powinien rozpoznać właściwą intencję dla wypowiedzi z korpusu"
        );
    }

    @Test
    void achievesHighMacroScoreAcrossAllElevenIntents() {
        final Map<Intent, Integer> hits = new EnumMap<>(Intent.class);
        final Map<Intent, Integer> pred = new EnumMap<>(Intent.class);
        final Map<Intent, Integer> gold = new EnumMap<>(Intent.class);
        for (final Sample sample : UtteranceParserTest.CORPUS) {
            final Intent actual = UtteranceParserTest.PARSER.parse(sample.text()).intent();
            gold.merge(sample.expected(), 1, Integer::sum);
            pred.merge(actual, 1, Integer::sum);
            if (actual == sample.expected()) {
                hits.merge(actual, 1, Integer::sum);
            }
        }
        double sum = 0.0d;
        for (final Intent intent : Intent.values()) {
            final double right = hits.getOrDefault(intent, 0);
            final double denom = pred.getOrDefault(intent, 0) + gold.getOrDefault(intent, 0);
            sum += 2.0d * right / denom;
        }
        Assertions.assertTrue(
            sum / Intent.values().length >= 0.90d,
            "Średnie makro F1 dla wszystkich 11 intencji powinno wynosić co najmniej 0,90"
        );
    }

    private static Stream<Arguments> samples() {
        return UtteranceParserTest.CORPUS.stream()
            .map(sample -> Arguments.of(sample.text(), sample.expected()));
    }

    private static List<Sample> loadCorpus() {
        return Arrays.stream(
            Pattern.compile("\\R").split(
                """
                    FIND_ROOM|329 w C-13
                    FIND_ROOM|Gdzie jest pokój 1.14 w Serowcu?
                    FIND_ROOM|Szukam audytorium w D-21
                    OPEN_BUILDING|Pokaż budynek C-13
                    OPEN_BUILDING|Otwórz Bibliotech na mapie
                    OPEN_BUILDING|Gdzie jest Gmach Główny?
                    FIND_ENTRANCE|Gdzie jest bezprogowe wejście do C-13?
                    FIND_ENTRANCE|Pokaż podjazd do A-1
                    FIND_ENTRANCE|Którędy wejść do D-21?
                    CHECK_BARRIERS|Czy w C-13 są jakieś bariery?
                    CHECK_BARRIERS|Jakie przeszkody w Bibliotechu?
                    CHECK_BARRIERS|Sprawdź utrudnienia w A-1
                    CHECK_LIFT_TOILET|Czy w C-13 jest winda?
                    CHECK_LIFT_TOILET|Gdzie jest dostępna toaleta w D-21?
                    CHECK_LIFT_TOILET|Czy w A-1 jest WC dla wózka?
                    REPORT_BARRIER|Przy wejściu do C-13 nie działa winda
                    REPORT_BARRIER|Zgłoś barierę: zepsute drzwi w D-21
                    REPORT_BARRIER|Wysoki próg przy wejściu do A-1
                    CONFIRM_YES|Tak
                    CONFIRM_YES|Tak, wyślij zgłoszenie
                    CONFIRM_YES|Zgadza się
                    CONFIRM_NO|Nie
                    CONFIRM_NO|Nie, dziękuję
                    CONFIRM_NO|Nie, to schody
                    OPEN_HELP|Pomoc
                    OPEN_HELP|Co potrafisz zrobić?
                    OPEN_HELP|Jak to działa?
                    OUT_OF_SCOPE|Jak dojechać tramwajem do C-13?
                    OUT_OF_SCOPE|Pokaż mój plan zajęć na jutro
                    OUT_OF_SCOPE|Jaka będzie jutro pogoda?
                    UNKNOWN|
                    UNKNOWN|Dzień dobry
                    UNKNOWN|Zupełnie niezwiązane słowa""",
                -1
            )
        ).map(UtteranceParserTest::parseSample).toList();
    }

    private static Sample parseSample(final String row) {
        final int sep = row.indexOf('|');
        return new Sample(row.substring(sep + 1), Intent.valueOf(row.substring(0, sep)));
    }

    /**
     * Próbka korpusu z oczekiwaną intencją.
     *
     * @param text Surowa polska wypowiedź
     * @param expected Oczekiwana intencja
     * @since 0.1.0
     */
    private record Sample(String text, Intent expected) {
    }
}
