/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlg;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/**
 * Przygotowuje polski komunikat asystenta do syntezy mowy (TTS): rozwija skróty, akronimy,
 * jednostki długości z poprawną odmianą, liczebniki rzymskie pięter, poziomy ujemne oraz
 * symbole budynków kampusu (np. {@code C-13} na {@code ce trzynaście}).
 *
 * <p>Wymagania: US4.2, NFR-42</p>
 *
 * @param text Tekst komunikatu wyświetlany użytkownikowi
 * @since 0.1.0
 */
public record TtsTextNormalizer(String text) {

    /** Symbol budynku złożony z jednej litery, myślnika i numeru, np. {@code C-13}. */
    private static final Pattern BUILDING = Pattern.compile("\\b([A-Za-z])-(\\d{1,2})\\b");

    /** Liczebnik rzymski poprzedzający słowo piętro lub wejście. */
    private static final Pattern ROMAN = Pattern.compile(
        "\\b(I|II|III|IV|V)\\s+(piętro|wejście)\\b"
    );

    /** Poziom ujemny, np. {@code piętro -1} albo {@code poziom -2}. */
    private static final Pattern NEG_FLOOR = Pattern.compile(
        "(?i)\\b(piętro|poziom)\\s+-(\\d{1,2})\\b"
    );

    /** Poziom zerowy zamieniany na naturalny parter. */
    private static final Pattern ZERO_FLOOR = Pattern.compile(
        "(?i)\\b(?:piętro|poziom)\\s+0\\b"
    );

    /** Odległość w metrach. */
    private static final Pattern METERS = Pattern.compile("\\b(\\d+)\\s*m\\b");

    /** Wymiar w centymetrach. */
    private static final Pattern CENTIMETERS = Pattern.compile("\\b(\\d+)\\s*cm\\b");

    /** Polskie nazwy liter alfabetu łacińskiego (A–Z) do czytania symboli budynków. */
    private static final List<String> LETTERS = List.of(
        "a", "be", "ce", "de", "e", "ef", "gie", "ha", "i", "jot", "ka", "el", "em",
        "en", "o", "pe", "ku", "er", "es", "te", "u", "fał", "wu", "iks", "igrek", "zet"
    );

    /** Polskie liczebniki 0–19. */
    private static final List<String> UNITS = List.of(
        "zero", "jeden", "dwa", "trzy", "cztery", "pięć", "sześć", "siedem", "osiem",
        "dziewięć", "dziesięć", "jedenaście", "dwanaście", "trzynaście", "czternaście",
        "piętnaście", "szesnaście", "siedemnaście", "osiemnaście", "dziewiętnaście"
    );

    /** Polskie dziesiątki 20–90. */
    private static final List<String> TENS = List.of(
        "dwadzieścia", "trzydzieści", "czterdzieści", "pięćdziesiąt",
        "sześćdziesiąt", "siedemdziesiąt", "osiemdziesiąt", "dziewięćdziesiąt"
    );

    /** Odmiana liczebników rzymskich rodzaju nijakiego (piętro, wejście). */
    private static final Map<String, String> ORDINALS = Map.of(
        "I", "pierwsze",
        "II", "drugie",
        "III", "trzecie",
        "IV", "czwarte",
        "V", "piąte"
    );

    /** Stałe rozwinięcia skrótów i akronimów uczelnianych. */
    private static final List<Rule> RULES = List.of(
        new Rule(Pattern.compile("\\bBOK\\b"), "Biuro Obsługi Klienta"),
        new Rule(Pattern.compile("\\bPWr\\b"), "Politechnika Wrocławska"),
        new Rule(Pattern.compile("\\bWC\\b"), "toaleta"),
        new Rule(Pattern.compile("\\bnr\\.?(?=\\s)"), "numer"),
        new Rule(Pattern.compile("\\bgodz\\."), "godzina"),
        new Rule(Pattern.compile("\\bbud\\."), "budynek"),
        new Rule(Pattern.compile("\\bul\\."), "ulica"),
        new Rule(Pattern.compile("\\bal\\."), "aleja"),
        new Rule(Pattern.compile("\\bpl\\."), "plac")
    );

    /**
     * Zwraca tekst z rozwiniętymi skrótami i symbolami gotowy dla syntezatora mowy.
     *
     * @return Tekst przygotowany do odczytu na głos po polsku
     */
    public String spoken() {
        String out = TtsTextNormalizer.BUILDING.matcher(this.text)
            .replaceAll(TtsTextNormalizer::speakBuilding);
        out = TtsTextNormalizer.ROMAN.matcher(out).replaceAll(TtsTextNormalizer::speakRoman);
        out = TtsTextNormalizer.NEG_FLOOR.matcher(out)
            .replaceAll(TtsTextNormalizer::speakNegativeFloor);
        out = TtsTextNormalizer.ZERO_FLOOR.matcher(out).replaceAll("parter");
        out = TtsTextNormalizer.METERS.matcher(out)
            .replaceAll(hit -> TtsTextNormalizer.speakUnit(hit, "metr", "metry", "metrów"));
        out = TtsTextNormalizer.CENTIMETERS.matcher(out).replaceAll(
            hit -> TtsTextNormalizer.speakUnit(hit, "centymetr", "centymetry", "centymetrów")
        );
        for (final Rule rule : TtsTextNormalizer.RULES) {
            out = rule.pattern().matcher(out).replaceAll(rule.replacement());
        }
        return out;
    }

    private static String speakBuilding(final MatchResult hit) {
        return TtsTextNormalizer.LETTERS.get(
            hit.group(1).toUpperCase(Locale.ROOT).charAt(0) - 'A'
        ).concat(" ").concat(TtsTextNormalizer.speakNumber(Integer.parseInt(hit.group(2))));
    }

    private static String speakRoman(final MatchResult hit) {
        return TtsTextNormalizer.ORDINALS.getOrDefault(hit.group(1), hit.group(1))
            .concat(" ")
            .concat(hit.group(2));
    }

    private static String speakNegativeFloor(final MatchResult hit) {
        return hit.group(1)
            .concat(" minus ")
            .concat(TtsTextNormalizer.speakNumber(Integer.parseInt(hit.group(2))));
    }

    private static String speakUnit(
        final MatchResult hit, final String one, final String few, final String many
    ) {
        final int value = Integer.parseInt(hit.group(1));
        final String unit;
        if (value == 1) {
            unit = one;
        } else if (TtsTextNormalizer.isFew(value)) {
            unit = few;
        } else {
            unit = many;
        }
        return hit.group(1).concat(" ").concat(unit);
    }

    private static boolean isFew(final int value) {
        final int mod = value % 10;
        return mod >= 2 && mod <= 4 && !TtsTextNormalizer.isTeen(value);
    }

    private static boolean isTeen(final int value) {
        final int teen = value % 100;
        return teen >= 12 && teen <= 14;
    }

    private static String speakNumber(final int value) {
        final String result;
        if (value < 20) {
            result = TtsTextNormalizer.UNITS.get(value);
        } else {
            final String tens = TtsTextNormalizer.TENS.get(value / 10 - 2);
            final int rem = value % 10;
            if (rem == 0) {
                result = tens;
            } else {
                result = tens.concat(" ").concat(TtsTextNormalizer.UNITS.get(rem));
            }
        }
        return result;
    }

    /**
     * Pojedyncza reguła rozwinięcia skrótu dla syntezy mowy.
     *
     * @param pattern Wzorzec dopasowywanego skrótu
     * @param replacement Pełna forma wymawiana po polsku
     * @since 0.1.0
     */
    private record Rule(Pattern pattern, String replacement) {
    }
}
