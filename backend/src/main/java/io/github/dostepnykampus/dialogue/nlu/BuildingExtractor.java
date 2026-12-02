/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import io.github.dostepnykampus.dialogue.domain.SlotResolution;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wyodrębnia symbol budynku ze znormalizowanej wypowiedzi na podstawie katalogu symboli,
 * potocznych nazw kampusu i dopasowania przybliżonego o odległości edycyjnej jeden.
 *
 * <p>Wymagania: US4.2, US4.3</p>
 *
 * @param symbols Dozwolone symbole budynków kampusu, np. {@code C-13}
 * @since 0.1.0
 */
public record BuildingExtractor(Set<String> symbols) {

    /** Wzorzec symbolu budynku po normalizacji, np. {@code c 13} albo {@code c13}. */
    private static final Pattern SYMBOL = Pattern.compile(
        "(?<![a-z0-9])([a-z])\\s*(\\d{1,2})(?![a-z0-9])"
    );

    /** Słowo o długości co najmniej pięciu liter sprawdzane przybliżenie z aliasami. */
    private static final Pattern WORD = Pattern.compile("[a-z]{5,}");

    /** Słownik popularnych nazw budynków PWr po złożeniu polskich znaków. */
    private static final Map<String, String> ALIASES = Map.of(
        "serowiec", "C-13",
        "gmach glowny", "A-1",
        "rektorat", "A-1",
        "bibliotech", "D-21",
        "geocentrum", "L-1",
        "strefa kultury studenckiej", "C-18",
        "sks", "C-18",
        "technopolis", "C-16",
        "architektura", "E-1"
    );

    /**
     * Utrwala katalog znanych symboli budynków.
     *
     * @param symbols Dozwolone symbole budynków kampusu
     */
    public BuildingExtractor {
        symbols = Set.copyOf(symbols);
    }

    /**
     * Rozpoznaje symbol budynku w znormalizowanej wypowiedzi.
     *
     * @param text Znormalizowany tekst wypowiedzi
     * @return Wynik rozpoznania symbolu budynku
     */
    public SlotResolution<String> extract(final String text) {
        final Set<String> exact = this.exactMatches(text);
        final SlotResolution<String> result;
        if (exact.isEmpty()) {
            result = BuildingExtractor.resolve(this.fuzzyMatches(text), 0.65d, false);
        } else {
            result = BuildingExtractor.resolve(exact, 1.0d, true);
        }
        return result;
    }

    private Set<String> exactMatches(final String text) {
        final Set<String> found = new LinkedHashSet<>();
        final String padded = " ".concat(text).concat(" ");
        for (final Map.Entry<String, String> entry : BuildingExtractor.ALIASES.entrySet()) {
            if (this.symbols.contains(entry.getValue())
                && padded.contains(" ".concat(entry.getKey()).concat(" "))) {
                found.add(entry.getValue());
            }
        }
        final Matcher matcher = BuildingExtractor.SYMBOL.matcher(text);
        while (matcher.find()) {
            final String code = BuildingExtractor.format(matcher);
            if (this.symbols.contains(code)) {
                found.add(code);
            }
        }
        return found;
    }

    private Set<String> fuzzyMatches(final String text) {
        final Set<String> found = new TreeSet<>();
        final Matcher matcher = BuildingExtractor.SYMBOL.matcher(text);
        while (matcher.find()) {
            final String code = BuildingExtractor.format(matcher);
            for (final String known : this.symbols) {
                if (BuildingExtractor.withinOne(code, known)) {
                    found.add(known);
                }
            }
        }
        final Matcher words = BuildingExtractor.WORD.matcher(text);
        while (words.find()) {
            this.addAliasFuzzy(words.group(), found);
        }
        return found;
    }

    private void addAliasFuzzy(final String word, final Set<String> found) {
        for (final Map.Entry<String, String> entry : BuildingExtractor.ALIASES.entrySet()) {
            if (this.symbols.contains(entry.getValue())
                && entry.getKey().indexOf(' ') == -1
                && BuildingExtractor.withinOne(word, entry.getKey())) {
                found.add(entry.getValue());
            }
        }
    }

    private static SlotResolution<String> resolve(
        final Set<String> matches, final double score, final boolean confident
    ) {
        final List<SlotResolution.Candidate<String>> list = matches.stream()
            .map(item -> new SlotResolution.Candidate<>(item, score))
            .toList();
        final SlotResolution<String> result;
        if (list.isEmpty()) {
            result = new SlotResolution.Missing<>();
        } else if (list.size() == 1 && confident) {
            result = new SlotResolution.Confident<>(list.getFirst());
        } else if (list.size() == 1) {
            result = new SlotResolution.Uncertain<>(list.getFirst());
        } else {
            result = new SlotResolution.Ambiguous<>(list);
        }
        return result;
    }

    private static String format(final Matcher matcher) {
        return matcher.group(1).toUpperCase(Locale.ROOT).concat("-").concat(matcher.group(2));
    }

    private static boolean withinOne(final String left, final String right) {
        final int gap = Math.abs(left.length() - right.length());
        final boolean match;
        if (gap > 1) {
            match = false;
        } else if (gap == 0) {
            match = BuildingExtractor.oneDiff(left, right);
        } else if (left.length() + 1 == right.length()) {
            match = BuildingExtractor.oneSkip(left, right);
        } else {
            match = BuildingExtractor.oneSkip(right, left);
        }
        return match;
    }

    private static boolean oneDiff(final String left, final String right) {
        int diffs = 0;
        for (int idx = 0; idx < left.length(); idx += 1) {
            if (left.charAt(idx) != right.charAt(idx)) {
                diffs += 1;
            }
        }
        return diffs == 1;
    }

    private static boolean oneSkip(final String shorter, final String longer) {
        int pos = 0;
        while (pos < shorter.length() && shorter.charAt(pos) == longer.charAt(pos)) {
            pos += 1;
        }
        return shorter.substring(pos).equals(longer.substring(pos + 1));
    }
}
