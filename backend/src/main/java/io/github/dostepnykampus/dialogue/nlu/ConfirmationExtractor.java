/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import io.github.dostepnykampus.dialogue.domain.SlotResolution;
import java.util.Arrays;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Wyodrębnia potwierdzenie lub zaprzeczenie frazowe ze znormalizowanej wypowiedzi,
 * nie myląc go z opisem usterki typu „nie działa winda”.
 *
 * <p>Wymagania: US4.2, US4.3</p>
 *
 * @since 0.1.0
 */
public record ConfirmationExtractor() {

    /** Grzecznościowy zwrot na początku albo końcu wypowiedzi. */
    private static final Pattern EDGE = Pattern.compile("^(?:prosze\\s+)|(?:\\s+prosze)$");

    /** Pełne wyrażenia potwierdzenia. */
    private static final Set<String> YES_EXACT = ConfirmationExtractor.phrases(
        "tak", "zgadza się", "potwierdzam", "jasne", "dobrze", "pewnie", "oczywiście", "ok", "okej"
    );

    /** Pełne wyrażenia odmowy. */
    private static final Set<String> NO_EXACT = ConfirmationExtractor.phrases(
        "nie", "nie dzięki", "nie dziękuję", "nie zgadza się", "błędnie", "źle", "to nie to"
    );

    /** Opis usterki zaczynający się od „nie”, który nie jest odmową potwierdzenia. */
    private static final Pattern DEFECT = Pattern.compile(
        "^nie\\s+(?:dziala|ma|moge|da|otwiera|widze|slychac|swieci|jezdzi)\\b.*"
    );

    /**
     * Rozpoznaje potwierdzenie frazowe w znormalizowanej wypowiedzi.
     *
     * @param text Znormalizowany tekst wypowiedzi
     * @return Wynik rozpoznania potwierdzenia albo brak
     */
    public SlotResolution<Confirmation> extract(final String text) {
        final String phrase = ConfirmationExtractor.EDGE.matcher(text).replaceAll("").trim();
        final SlotResolution<Confirmation> result;
        if (ConfirmationExtractor.YES_EXACT.contains(phrase) || phrase.startsWith("tak ")) {
            result = new SlotResolution.Confident<>(
                new SlotResolution.Candidate<>(Confirmation.YES, 1.0d)
            );
        } else if (ConfirmationExtractor.isRejection(phrase)) {
            result = new SlotResolution.Confident<>(
                new SlotResolution.Candidate<>(Confirmation.NO, 1.0d)
            );
        } else {
            result = new SlotResolution.Missing<>();
        }
        return result;
    }

    private static boolean isRejection(final String phrase) {
        return ConfirmationExtractor.NO_EXACT.contains(phrase)
            || "anuluj".equals(phrase)
            || phrase.startsWith("anuluj ")
            || ConfirmationExtractor.isReplyNegation(phrase);
    }

    private static boolean isReplyNegation(final String phrase) {
        return phrase.startsWith("nie ")
            && !ConfirmationExtractor.DEFECT.matcher(phrase).matches();
    }

    private static Set<String> phrases(final String... items) {
        return Arrays.stream(items)
            .map(item -> new SpeechNormalizer(item).normalized())
            .collect(Collectors.toUnmodifiableSet());
    }
}
