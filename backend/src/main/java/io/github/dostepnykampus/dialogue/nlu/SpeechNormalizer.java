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

    /** Podział tabeli liczebników na wiersze. */
    private static final Pattern LINES = Pattern.compile("\\R");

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
        final Map<String, List<String>> suffixes = Map.of(
            "h", List.of("y", "a", "e", "ego", "ej", "emu", "ym", "ymi"),
            "s", List.of("i", "a", "ie", "iego", "iej", "iemu", "im", "imi"),
            "t", List.of("", "a", "e", "ego", "ej", "emu", "m", "mi")
        );
        final String table = """
            0 0 0 h zerow zero
            1 1 0 h pierwsz jeden jedna jedno jednego jednej jednemu jednym
            2 1 0 s drug dwa dwie dwoch dwu dwom dwoma dwiema
            3 1 0 t trzeci trzy trzech trzem trzema
            4 1 0 h czwart cztery czterech czterem czterema
            5 1 0 h piat piec pieciu piecioma
            6 1 0 h szost szesc szesciu szescioma
            7 1 0 h siodm siedem siedmiu siedmioma
            8 1 0 h osm osiem osmiu osmioma
            9 1 0 h dziewiat dziewiec dziewieciu dziewiecioma
            10 2 0 h dziesiat dziesiec dziesieciu dziesiecioma
            11 2 0 h jedenast jedenascie jedenastu jedenastoma
            12 2 0 h dwunast dwanascie dwunastu dwunastoma
            13 2 0 h trzynast trzynascie trzynastu trzynastoma
            14 2 0 h czternast czternascie czternastu czternastoma
            15 2 0 h pietnast pietnascie pietnastu pietnastoma
            16 2 0 h szesnast szesnascie szesnastu szesnastoma
            17 2 0 h siedemnast siedemnascie siedemnastu siedemnastoma
            18 2 0 h osiemnast osiemnascie osiemnastu osiemnastoma
            19 2 0 h dziewietnast dziewietnascie dziewietnastu dziewietnastoma
            20 2 1 h dwudziest dwadziescia dwudziestu dwudziestoma
            30 2 1 h trzydziest trzydziesci trzydziestu trzydziestoma
            40 2 1 h czterdziest czterdziesci czterdziestu czterdziestoma
            50 2 1 h piecdziesiat piecdziesiat piecdziesieciu piecdziesiecioma
            60 2 1 h szescdziesiat szescdziesiat szescdziesieciu szescdziesiecioma
            70 2 1 h siedemdziesiat siedemdziesiat siedemdziesieciu siedemdziesiecioma
            80 2 1 h osiemdziesiat osiemdziesiat osiemdziesieciu osiemdziesiecioma
            90 2 1 h dziewiecdziesiat dziewiecdziesiat dziewiecdziesieciu dziewiecdziesiecioma
            100 3 2 h setn sto stu stoma
            200 3 2 h dwusetn dwiescie dwustu dwustoma
            300 3 2 h trzysetn trzysta trzystu trzystoma
            400 3 2 h czterysetn czterysta czterystu czterystoma
            500 3 2 h piecsetn piecset pieciuset pieciusetoma
            600 3 2 h szescsetn szescset szesciuset szesciusetoma
            700 3 2 h siedemsetn siedemset siedmiuset siedmiusetoma
            800 3 2 h osiemsetn osiemset osmiuset osmiusetoma
            900 3 2 h dziewiecsetn dziewiecset dziewieciuset dziewieciusetoma
            1000 4 3 h tysieczn tysiac tysiaca tysiacu tysiacem tysiecy""";
        for (final String row : SpeechNormalizer.LINES.split(table, -1)) {
            final String[] parts = SpeechNormalizer.SPACES.split(row, -1);
            final Numeral num = new Numeral(
                Integer.parseInt(parts[0]),
                Integer.parseInt(parts[1]),
                Integer.parseInt(parts[2])
            );
            for (final String end : suffixes.getOrDefault(parts[3], List.of())) {
                map.put(parts[4].concat(end), num);
            }
            for (int idx = 5; idx < parts.length; idx += 1) {
                map.put(parts[idx], num);
            }
        }
        return Map.copyOf(map);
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
