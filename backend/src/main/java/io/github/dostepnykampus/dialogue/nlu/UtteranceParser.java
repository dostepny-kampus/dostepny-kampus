/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import io.github.dostepnykampus.dialogue.domain.SlotResolution;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Klasyfikator 11 intencji łączący wieloslotowy ekstraktor encji z wykrywaniem zapytań
 * spoza zakresu aplikacji ({@link Intent#OUT_OF_SCOPE}).
 *
 * <p>Wymagania: US4.2, US4.3, US18.2, BR-25</p>
 *
 * @param entities Wieloslotowy ekstraktor encji
 * @since 0.1.0
 */
public record UtteranceParser(EntityExtractor entities) {

    /** Podział tabeli słów kluczowych na wiersze. */
    private static final Pattern LINES = Pattern.compile("\\R");

    /** Podział fraz po przecinku. */
    private static final Pattern COMMAS = Pattern.compile(",");

    /** Słowa kluczowe wskazujące konkretne intencje po normalizacji. */
    private static final Map<Intent, List<String>> CUES = UtteranceParser.buildCues();

    /**
     * Buduje parser dla podanego katalogu symboli budynków kampusu.
     *
     * @param symbols Dozwolone symbole budynków kampusu
     */
    public UtteranceParser(final Set<String> symbols) {
        this(new EntityExtractor(symbols));
    }

    /**
     * Normalizuje wypowiedź, wyodrębnia wszystkie sloty i klasyfikuje jedną z 11 intencji.
     *
     * @param raw Surowa wypowiedź z ASR albo pola tekstowego
     * @return Sparsowana wypowiedź z intencją i slotami
     */
    public ParsedUtterance parse(final String raw) {
        final String text = new SpeechNormalizer(raw).normalized();
        final ExtractedSlots slots = this.entities.extract(raw);
        return new ParsedUtterance(UtteranceParser.classify(text, slots), slots, text);
    }

    private static Intent classify(final String text, final ExtractedSlots slots) {
        final Intent intent;
        if (UtteranceParser.matches(text, Intent.OUT_OF_SCOPE)) {
            intent = Intent.OUT_OF_SCOPE;
        } else if (UtteranceParser.matches(text, Intent.OPEN_HELP)) {
            intent = Intent.OPEN_HELP;
        } else if (UtteranceParser.isConfirm(slots, Confirmation.YES)) {
            intent = Intent.CONFIRM_YES;
        } else if (UtteranceParser.isConfirm(slots, Confirmation.NO)) {
            intent = Intent.CONFIRM_NO;
        } else if (UtteranceParser.matches(text, Intent.REPORT_BARRIER)) {
            intent = Intent.REPORT_BARRIER;
        } else {
            intent = UtteranceParser.classifyQuery(text, slots);
        }
        return intent;
    }

    private static Intent classifyQuery(final String text, final ExtractedSlots slots) {
        final Intent intent;
        if (UtteranceParser.matches(text, Intent.CHECK_BARRIERS)) {
            intent = Intent.CHECK_BARRIERS;
        } else if (UtteranceParser.matches(text, Intent.FIND_ENTRANCE)) {
            intent = Intent.FIND_ENTRANCE;
        } else if (UtteranceParser.matches(text, Intent.CHECK_LIFT_TOILET)) {
            intent = Intent.CHECK_LIFT_TOILET;
        } else if (UtteranceParser.isPresent(slots.room())
            || UtteranceParser.matches(text, Intent.FIND_ROOM)) {
            intent = Intent.FIND_ROOM;
        } else if (UtteranceParser.isPresent(slots.building())) {
            intent = Intent.OPEN_BUILDING;
        } else if (UtteranceParser.isPresent(slots.barrier())) {
            intent = Intent.REPORT_BARRIER;
        } else {
            intent = Intent.UNKNOWN;
        }
        return intent;
    }

    private static boolean isConfirm(final ExtractedSlots slots, final Confirmation expected) {
        return slots.confirmation() instanceof SlotResolution.Confident<Confirmation> found
            && found.candidate().value() == expected;
    }

    private static boolean isPresent(final SlotResolution<?> resolution) {
        return !(resolution instanceof SlotResolution.Missing<?>);
    }

    private static boolean matches(final String text, final Intent intent) {
        final String padded = " ".concat(text).concat(" ");
        return UtteranceParser.CUES.getOrDefault(intent, List.of())
            .stream()
            .anyMatch(cue -> padded.contains(" ".concat(cue)));
    }

    private static Map<Intent, List<String>> buildCues() {
        final String table = """
            OUT_OF_SCOPE|tramwaj,autobus,mpk,plan zajęć,rozkład jazdy,pogoda
            OUT_OF_SCOPE|wykład,egzamin,sklep,stołówka,obiad,taksówka
            OPEN_HELP|pomoc,co potrafisz,jak to działa,instrukcja,jak używać,co możesz
            REPORT_BARRIER|zgłoś,zgłaszam,nie działa,zepsut,awari,uszkodz,zablokowan
            REPORT_BARRIER|nieczyn,popsut,zamknięt,brak podjazdu,za wąsk,strome schody,wysoki próg
            CHECK_BARRIERS|barier,przeszkod,utrudnien,problemy z dostęp
            FIND_ENTRANCE|wejści,bezprogow,pochylni,podjazd,wejść do,najlepsze drzwi
            CHECK_LIFT_TOILET|wind,toalet,łazien,wc,ubikacj,podnośnik
            FIND_ROOM|sala,sali,salę,pokój,pokoju,gabinet,audytorium,laboratorium""";
        final Map<Intent, List<String>> map = new EnumMap<>(Intent.class);
        for (final String row : UtteranceParser.LINES.split(table, -1)) {
            final int sep = row.indexOf('|');
            final Intent intent = Intent.valueOf(row.substring(0, sep));
            final List<String> list = map.computeIfAbsent(intent, key -> new ArrayList<>(12));
            for (final String raw : UtteranceParser.COMMAS.split(row.substring(sep + 1), -1)) {
                list.add(new SpeechNormalizer(raw).normalized());
            }
        }
        return Map.copyOf(map);
    }
}
