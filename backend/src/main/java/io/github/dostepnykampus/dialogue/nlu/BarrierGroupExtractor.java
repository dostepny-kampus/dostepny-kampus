/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import io.github.dostepnykampus.dialogue.domain.SlotResolution;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Wyodrębnia grupę barier ze znormalizowanej wypowiedzi metodą najdłuższego dopasowania
 * fraz ze słownika z prefiksami. W przeciwieństwie do jednowartościowego dopasowania zwraca
 * {@link SlotResolution.Ambiguous}, gdy zdanie wskazuje kilka grup naraz.
 *
 * <p>Wymagania: US4.3</p>
 *
 * @since 0.1.0
 */
public record BarrierGroupExtractor() {

    /** Podział tabeli słownika na wiersze. */
    private static final Pattern LINES = Pattern.compile("\\R");

    /** Podział słów w znormalizowanej wypowiedzi. */
    private static final Pattern SPACES = Pattern.compile("\\s+");

    /** Samodzielne odpowiedzi oznaczające grupę „Inne”. */
    private static final Set<String> STANDALONE_OTHER = Set.of(
        "inne", "inna", "inny", "cos innego", "inna bariera", "inny problem"
    );

    /** Posortowana od najdłuższych lista fraz słownika grup barier. */
    private static final List<Phrase> PHRASES = BarrierGroupExtractor.buildPhrases();

    /**
     * Rozpoznaje grupę barier w znormalizowanej wypowiedzi.
     *
     * @param text Znormalizowany tekst wypowiedzi
     * @return Wynik rozpoznania grupy barier
     */
    public SlotResolution<BarrierGroupTag> extract(final String text) {
        final SlotResolution<BarrierGroupTag> result;
        if (text.isEmpty()) {
            result = new SlotResolution.Missing<>();
        } else if (BarrierGroupExtractor.STANDALONE_OTHER.contains(text)) {
            result = new SlotResolution.Confident<>(
                new SlotResolution.Candidate<>(BarrierGroupTag.OTHER, 1.0d)
            );
        } else {
            result = BarrierGroupExtractor.resolve(
                BarrierGroupExtractor.scan(BarrierGroupExtractor.SPACES.split(text, -1))
            );
        }
        return result;
    }

    private static Set<BarrierGroupTag> scan(final String... tokens) {
        final Set<BarrierGroupTag> found = new LinkedHashSet<>();
        int idx = 0;
        while (idx != tokens.length) {
            final Optional<Phrase> hit = BarrierGroupExtractor.firstMatch(tokens, idx);
            if (hit.isPresent()) {
                found.add(hit.get().group());
                idx += hit.get().words().size();
            } else {
                idx += 1;
            }
        }
        return found;
    }

    private static Optional<Phrase> firstMatch(final String[] tokens, final int start) {
        return BarrierGroupExtractor.PHRASES.stream()
            .filter(phrase -> phrase.matchesAt(tokens, start))
            .findFirst();
    }

    private static SlotResolution<BarrierGroupTag> resolve(final Set<BarrierGroupTag> found) {
        final SlotResolution<BarrierGroupTag> result;
        if (found.isEmpty()) {
            result = new SlotResolution.Missing<>();
        } else if (found.size() == 1) {
            result = new SlotResolution.Confident<>(
                new SlotResolution.Candidate<>(found.iterator().next(), 1.0d)
            );
        } else {
            result = new SlotResolution.Ambiguous<>(
                found.stream()
                    .map(group -> new SlotResolution.Candidate<>(group, 0.7d))
                    .toList()
            );
        }
        return result;
    }

    private static List<Phrase> buildPhrases() {
        final String table = """
            ENTRANCE|drzwi,wejsci~,wejsc,domofon~,dzwonek,dzwonk~,klamk~
            ENTRANCE|schod~ przy wejsci~,schod~ przed wejsci~,schod~ do wejsci~
            ENTRANCE|schod~ do budynk~,schod~ przed budynk~
            VERTICAL|schod~,stopni~,stopien,porecz~,wind~,pochylni~,podjazd~
            VERTICAL|rampa,rampy,rampie,podnosnik~,platform~
            HORIZONTAL|prog,progu,progi,progiem,progow,korytarz~,przejsci~,przeszkod~
            HORIZONTAL|nawierzchni~,chodnik~,kraweznik~,dziur~,bruk~,zwir~
            TOILETS|toalet~,wc,lazien~,ubikacj~,sanitariat~,kibel~,kibl~
            ORIENTATION|oznakowani~,oznaczen~,tabliczk~,drogowskaz~,napis~,kontrast~
            ORIENTATION|plan,planu,planie,tyflograf~,brajl~,braill~,indukcyj~
            OTHER|parking~,ewakuac~,okienk~,lada,lady,ladzie,recepcj~,dziekanat~,portierni~""";
        final List<Phrase> all = new ArrayList<>(64);
        final Pattern comma = Pattern.compile(",");
        for (final String row : BarrierGroupExtractor.LINES.split(table, -1)) {
            final int sep = row.indexOf('|');
            final BarrierGroupTag group = BarrierGroupTag.valueOf(row.substring(0, sep));
            for (final String item : comma.split(row.substring(sep + 1), -1)) {
                all.add(new Phrase(List.of(BarrierGroupExtractor.SPACES.split(item, -1)), group));
            }
        }
        all.sort(Comparator.comparingInt((Phrase item) -> item.words().size()).reversed());
        return List.copyOf(all);
    }

    /**
     * Jedna fraza słownika z obsługą prefiksów zakończonych gwiazdką.
     *
     * @param words Wzorce słów frazy
     * @param group Przypisana grupa barier
     * @since 0.1.0
     */
    private record Phrase(List<String> words, BarrierGroupTag group) {

        boolean matchesAt(final String[] tokens, final int start) {
            boolean matched = start + this.words.size() <= tokens.length;
            for (int off = 0; matched && off < this.words.size(); off += 1) {
                matched = Phrase.matchesWord(this.words.get(off), tokens[start + off]);
            }
            return matched;
        }

        private static boolean matchesWord(final String pattern, final String token) {
            final boolean hit;
            if (pattern.endsWith("~")) {
                hit = token.startsWith(pattern.substring(0, pattern.length() - 1));
            } else {
                hit = token.equals(pattern);
            }
            return hit;
        }
    }
}
