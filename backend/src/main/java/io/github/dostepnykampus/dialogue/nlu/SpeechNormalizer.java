/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Normalizuje tekst z rozpoznawania mowy po polsku do jednolitej postaci porównawczej:
 * składa polskie znaki do ASCII, czyści interpunkcję z zachowaniem minusa przed cyfrą
 * i zamienia polskie liczebniki słowne na cyfry.
 *
 * <p>Wymagania: US4.2, US4.3, NFR-42</p>
 *
 * @param raw Surowy tekst z transkrypcji albo z pola tekstowego
 * @since 0.1.0
 */
public record SpeechNormalizer(String raw) {

    /** Znak diakrytyczny z rozkładu NFD. */
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    /** Interpunkcja z zachowaniem minusa przed cyfrą oraz kropki między cyframi. */
    private static final Pattern PUNCT = Pattern.compile(
        "(?:(?<=\\S)-|-(?!\\d)|(?<!\\d)\\.|\\.(?!\\d)|[^\\p{L}\\p{N}\\s.-])"
    );

    /** Rozdzielenie słów po dowolnych białych znakach. */
    private static final Pattern SPACES = Pattern.compile("\\s+");

    /** Słownik polskich liczebników głównych i porządkowych po złożeniu znaków. */
    private static final Map<String, Numeral> NUMERALS = SpeechNormalizer.buildNumerals();

    /**
     * Zwraca znormalizowany tekst gotowy do ekstrakcji encji i klasyfikacji intencji.
     *
     * @return Znormalizowany tekst małymi literami ASCII z cyframi zamiast liczebników
     */
    public String normalized() {
        final String cleaned = SpeechNormalizer.PUNCT.matcher(
            SpeechNormalizer.MARKS.matcher(
                Normalizer.normalize(this.raw.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            ).replaceAll("").replace('ł', 'l')
        ).replaceAll(" ").trim();
        final String result;
        if (cleaned.isEmpty()) {
            result = "";
        } else {
            result = SpeechNormalizer.combine(SpeechNormalizer.SPACES.split(cleaned));
        }
        return result;
    }

    private static String combine(final String... tokens) {
        final List<String> out = new ArrayList<>(tokens.length);
        int total = -1;
        int allowed = 0;
        for (final String token : tokens) {
            final Numeral num = SpeechNormalizer.NUMERALS.get(token);
            if (num == null) {
                if (total >= 0) {
                    out.add(Integer.toString(total));
                    total = -1;
                    allowed = 0;
                }
                out.add(token);
            } else if (num.rank() > 0 && num.rank() <= allowed) {
                total += num.value();
                allowed = num.limit();
            } else {
                if (total >= 0) {
                    out.add(Integer.toString(total));
                }
                total = num.value();
                allowed = num.limit();
            }
        }
        if (total >= 0) {
            out.add(Integer.toString(total));
        }
        return String.join(" ", out);
    }

    private static Map<String, Numeral> buildNumerals() {
        final Map<String, Numeral> map = new HashMap<>(256);
        final List<String> hard = List.of("y", "a", "e", "ego", "ej", "emu", "ym", "ymi");
        SpeechNormalizer.put(map, new Numeral(0, 0, 0), "zerow", hard, "zero");
        SpeechNormalizer.putUnits(map, hard);
        SpeechNormalizer.putTeens(map, hard);
        SpeechNormalizer.putTens(map, hard);
        SpeechNormalizer.putHundreds(map, hard);
        SpeechNormalizer.put(
            map, new Numeral(1000, 4, 3), "tysieczn", hard,
            "tysiac", "tysiaca", "tysiacu", "tysiacem", "tysiecy"
        );
        return Map.copyOf(map);
    }

    private static void putUnits(final Map<String, Numeral> map, final List<String> hard) {
        final List<String> soft = List.of("i", "a", "ie", "iego", "iej", "iemu", "im", "imi");
        final List<String> third = List.of("", "a", "e", "ego", "ej", "emu", "m", "mi");
        SpeechNormalizer.put(
            map, new Numeral(1, 1, 0), "pierwsz", hard,
            "jeden", "jedna", "jedno", "jednego", "jednej", "jednemu", "jednym"
        );
        SpeechNormalizer.put(
            map, new Numeral(2, 1, 0), "drug", soft,
            "dwa", "dwie", "dwoch", "dwu", "dwom", "dwoma", "dwiema"
        );
        SpeechNormalizer.put(
            map, new Numeral(3, 1, 0), "trzeci", third, "trzy", "trzech", "trzem", "trzema"
        );
        SpeechNormalizer.put(
            map, new Numeral(4, 1, 0), "czwart", hard,
            "cztery", "czterech", "czterem", "czterema"
        );
        SpeechNormalizer.put(
            map, new Numeral(5, 1, 0), "piat", hard, "piec", "pieciu", "piecioma"
        );
        SpeechNormalizer.put(
            map, new Numeral(6, 1, 0), "szost", hard, "szesc", "szesciu", "szescioma"
        );
        SpeechNormalizer.put(
            map, new Numeral(7, 1, 0), "siodm", hard, "siedem", "siedmiu", "siedmioma"
        );
        SpeechNormalizer.put(
            map, new Numeral(8, 1, 0), "osm", hard, "osiem", "osmiu", "osmioma"
        );
        SpeechNormalizer.put(
            map, new Numeral(9, 1, 0), "dziewiat", hard,
            "dziewiec", "dziewieciu", "dziewiecioma"
        );
    }

    private static void putTeens(final Map<String, Numeral> map, final List<String> hard) {
        final String[][] defs = {
            {"dziesiat", "dziesiec", "dziesieciu", "dziesiecioma"},
            {"jedenast", "jedenascie", "jedenastu", "jedenastoma"},
            {"dwunast", "dwanascie", "dwunastu", "dwunastoma"},
            {"trzynast", "trzynascie", "trzynastu", "trzynastoma"},
            {"czternast", "czternascie", "czternastu", "czternastoma"},
            {"pietnast", "pietnascie", "pietnastu", "pietnastoma"},
            {"szesnast", "szesnascie", "szesnastu", "szesnastoma"},
            {"siedemnast", "siedemnascie", "siedemnastu", "siedemnastoma"},
            {"osiemnast", "osiemnascie", "osiemnastu", "osiemnastoma"},
            {"dziewietnast", "dziewietnascie", "dziewietnastu", "dziewietnastoma"},
        };
        for (int idx = 0; idx < defs.length; idx += 1) {
            SpeechNormalizer.putDef(map, new Numeral(10 + idx, 2, 0), hard, defs[idx]);
        }
    }

    private static void putTens(final Map<String, Numeral> map, final List<String> hard) {
        final String[][] defs = {
            {"dwudziest", "dwadziescia", "dwudziestu", "dwudziestoma"},
            {"trzydziest", "trzydziesci", "trzydziestu", "trzydziestoma"},
            {"czterdziest", "czterdziesci", "czterdziestu", "czterdziestoma"},
            {"piecdziesiat", "piecdziesiat", "piecdziesieciu", "piecdziesiecioma"},
            {"szescdziesiat", "szescdziesiat", "szescdziesieciu", "szescdziesiecioma"},
            {"siedemdziesiat", "siedemdziesiat", "siedemdziesieciu", "siedemdziesiecioma"},
            {"osiemdziesiat", "osiemdziesiat", "osiemdziesieciu", "osiemdziesiecioma"},
            {
                "dziewiecdziesiat", "dziewiecdziesiat",
                "dziewiecdziesieciu", "dziewiecdziesiecioma",
            },
        };
        for (int idx = 0; idx < defs.length; idx += 1) {
            SpeechNormalizer.putDef(
                map, new Numeral((idx + 2) * 10, 2, 1), hard, defs[idx]
            );
        }
    }

    private static void putHundreds(final Map<String, Numeral> map, final List<String> hard) {
        final String[][] defs = {
            {"setn", "sto", "stu", "stoma"},
            {"dwusetn", "dwiescie", "dwustu", "dwustoma"},
            {"trzysetn", "trzysta", "trzystu", "trzystoma"},
            {"czterysetn", "czterysta", "czterystu", "czterystoma"},
            {"piecsetn", "piecset", "pieciuset", "pieciusetoma"},
            {"szescsetn", "szescset", "szesciuset", "szesciusetoma"},
            {"siedemsetn", "siedemset", "siedmiuset", "siedmiusetoma"},
            {"osiemsetn", "osiemset", "osmiuset", "osmiusetoma"},
            {"dziewiecsetn", "dziewiecset", "dziewieciuset", "dziewieciusetoma"},
        };
        for (int idx = 0; idx < defs.length; idx += 1) {
            SpeechNormalizer.putDef(
                map, new Numeral((idx + 1) * 100, 3, 2), hard, defs[idx]
            );
        }
    }

    private static void putDef(
        final Map<String, Numeral> map, final Numeral num,
        final List<String> endings, final String... def
    ) {
        for (int idx = 1; idx < def.length; idx += 1) {
            map.put(def[idx], num);
        }
        for (final String end : endings) {
            map.put(def[0].concat(end), num);
        }
    }

    private static void put(
        final Map<String, Numeral> map, final Numeral num,
        final String stem, final List<String> endings, final String... forms
    ) {
        for (final String form : forms) {
            map.put(form, num);
        }
        for (final String end : endings) {
            map.put(stem.concat(end), num);
        }
    }

    /**
     * Wartość i rząd liczebnika potrzebne do składania liczb wielowyrazowych.
     *
     * @param value Wartość liczbowa słowa
     * @param rank Rząd liczebnika (0 zero, 1 jedności, 2 dziesiątki, 3 setki, 4 tysiąc)
     * @param limit Najwyższy rząd mogący dopełnić ten liczebnik
     * @since 0.1.0
     */
    private record Numeral(int value, int rank, int limit) { }
}
