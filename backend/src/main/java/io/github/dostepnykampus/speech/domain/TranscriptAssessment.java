/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.domain;

import io.github.dostepnykampus.speech.api.AsrOutcome;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Ocena surowej odpowiedzi transkrypcji: przeliczenie pewności z {@code avg_logprob},
 * odrzucenie ciszy powyżej progu {@code no_speech_prob > 0.65} oraz typowych halucynacji.
 *
 * <p>Wymagania: US4, BR-8, NFR-42</p>
 *
 * @param text Surowy tekst zwrócony przez silnik mowy
 * @param segments Metryki kolejnych segmentów nagrania
 * @since 0.1.0
 */
public record TranscriptAssessment(String text, List<Segment> segments) {

    /** Typowe napisy halucynowane przez model przy ciszy lub szumie. */
    private static final Set<String> HALLUCINATIONS = Set.of(
        "dziękuję", "dziękuję za uwagę", "dziękuję za obejrzenie",
        "subskrybuj", "napisy stworzone przez społeczność amara.org",
        "[muzyka]", "[cisza]", "[brawa]"
    );

    /**
     * Utrwala listę segmentów odpowiedzi.
     *
     * @param text Surowy tekst zwrócony przez silnik mowy
     * @param segments Metryki kolejnych segmentów nagrania
     */
    public TranscriptAssessment {
        segments = List.copyOf(segments);
    }

    /**
     * Zamienia wynik transkrypcji na typowany wynik rozpoznania albo ciszę.
     *
     * @return Rozpoznana wypowiedź z pewnością albo cisza
     */
    public AsrOutcome outcome() {
        final String clean = this.text.trim();
        final double silent = this.averageNoSpeech();
        final AsrOutcome result;
        if (clean.isEmpty() || silent > 0.65d || TranscriptAssessment.isHallucination(clean)) {
            result = new AsrOutcome.Silence();
        } else {
            result = new AsrOutcome.Transcribed(clean, this.confidence(), silent);
        }
        return result;
    }

    private double averageNoSpeech() {
        return this.segments.stream()
            .mapToDouble(Segment::noSpeechProb)
            .average()
            .orElse(0.0d);
    }

    private double confidence() {
        return this.segments.stream()
            .mapToDouble(Segment::avgLogProb)
            .average()
            .stream()
            .map(logprob -> Math.min(1.0d, Math.exp(logprob)))
            .findFirst()
            .orElse(1.0d);
    }

    private static boolean isHallucination(final String clean) {
        final String normalized = clean.toLowerCase(Locale.ROOT)
            .replaceAll("[.!?…]+$", "")
            .trim();
        return normalized.isEmpty() || TranscriptAssessment.HALLUCINATIONS.contains(normalized);
    }

    /**
     * Metryki pojedynczego segmentu rozpoznania.
     *
     * @param avgLogProb Logarytm prawdopodobieństwa tokenów w segmencie
     * @param noSpeechProb Prawdopodobieństwo braku mowy w segmencie
     * @since 0.1.0
     */
    public record Segment(double avgLogProb, double noSpeechProb) { }
}
