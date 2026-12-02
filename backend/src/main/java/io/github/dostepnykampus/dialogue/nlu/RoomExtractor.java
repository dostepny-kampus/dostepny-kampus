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
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wyodrębnia numer sali ze znormalizowanej wypowiedzi bez mylenia go z symbolem budynku
 * ani numerem piętra.
 *
 * <p>Wymagania: US4.2, US18.2</p>
 *
 * @since 0.1.0
 */
public record RoomExtractor() {

    /** Numer sali poprzedzony słowem kluczowym. */
    private static final Pattern EXPLICIT = Pattern.compile(
        "(?:sala|sali|sale|pokoj|pokoju|gabinet|nr)\\s+(\\d{1,3}(?:\\.\\d{1,2})?[a-z]?)(?![a-z0-9])"
    );

    /** Symbol budynku wycinany przed wyszukiwaniem bez słowa kluczowego. */
    private static final Pattern BUILDING = Pattern.compile(
        "(?<![a-z0-9])[a-z]\\s*\\d{1,2}(?![a-z0-9])"
    );

    /** Wzmianka o piętrze wycinana przed wyszukiwaniem bez słowa kluczowego. */
    private static final Pattern FLOOR = Pattern.compile(
        "(?:pietr[a-z]*\\s+-?\\d{1,2}|-?\\d{1,2}\\s+pietr[a-z]*)"
    );

    /** Samodzielny numer sali po wycięciu budynku i piętra. */
    private static final Pattern STANDALONE = Pattern.compile(
        "(?<![a-z0-9.-])(\\d{1,3}(?:\\.\\d{1,2}|[a-z])|\\d{3})(?![a-z0-9])"
    );

    /**
     * Rozpoznaje numer sali w znormalizowanej wypowiedzi.
     *
     * @param text Znormalizowany tekst wypowiedzi
     * @return Wynik rozpoznania numeru sali
     */
    public SlotResolution<String> extract(final String text) {
        final Set<String> direct = RoomExtractor.matches(RoomExtractor.EXPLICIT, text);
        final SlotResolution<String> result;
        if (direct.isEmpty()) {
            result = RoomExtractor.resolve(
                RoomExtractor.matches(
                    RoomExtractor.STANDALONE,
                    RoomExtractor.BUILDING.matcher(
                        RoomExtractor.FLOOR.matcher(text).replaceAll(" ")
                    ).replaceAll(" ")
                ),
                0.85d
            );
        } else {
            result = RoomExtractor.resolve(direct, 1.0d);
        }
        return result;
    }

    private static Set<String> matches(final Pattern pattern, final String text) {
        final Set<String> found = new LinkedHashSet<>();
        final Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group(1).toUpperCase(Locale.ROOT));
        }
        return found;
    }

    private static SlotResolution<String> resolve(final Set<String> values, final double score) {
        final List<SlotResolution.Candidate<String>> list = values.stream()
            .map(item -> new SlotResolution.Candidate<>(item, score))
            .toList();
        final SlotResolution<String> result;
        if (list.isEmpty()) {
            result = new SlotResolution.Missing<>();
        } else if (list.size() == 1) {
            result = new SlotResolution.Confident<>(list.getFirst());
        } else {
            result = new SlotResolution.Ambiguous<>(list);
        }
        return result;
    }
}
