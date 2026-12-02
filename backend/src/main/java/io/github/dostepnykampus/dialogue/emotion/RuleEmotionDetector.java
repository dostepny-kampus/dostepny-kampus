/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.emotion;

import io.github.dostepnykampus.dialogue.nlu.SpeechNormalizer;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Deterministyczny detektor emocji Fazy A rozpoznający frustrację, ironię (słowo pozytywne
 * w kontekście awarii lub bariery) oraz potrzebę uspokajającego prowadzenia krok po kroku.
 *
 * <p>Wymagania: US4.2, NFR-42</p>
 *
 * @since 0.1.0
 */
public record RuleEmotionDetector() {

    /** Rozdzielenie wierszy słownika wzorców emocji. */
    private static final Pattern LINES = Pattern.compile("\\R");

    /** Słowa pozytywne, które w zestawieniu z awarią oznaczają ironię. */
    private static final List<String> POSITIVE = RuleEmotionDetector.entries(
        """
            super
            swietnie
            brawo
            cudownie
            genialnie
            ekstra
            fantastycznie
            pieknie
            wspaniale
            rewelacj"""
    );

    /** Wskaźniki awarii albo bariery zmieniające pochwałę w ironię. */
    private static final List<String> FAILURE = RuleEmotionDetector.entries(
        """
            nie dziala
            zepsut
            awari
            zamkniet
            zablokowan
            nieczyn
            brak
            uszkodz"""
    );

    /** Wyraźne sygnały frustracji albo zniecierpliwienia. */
    private static final List<String> FRUSTRATION = RuleEmotionDetector.entries(
        """
            znowu
            kolejny raz
            ile mozna
            beznadziej
            koszmar
            wkurz
            denerwuj
            do bani
            tragedi
            bez sensu
            masakr
            nigdzie nie ma
            ciagle nie
            szlag
            kurde"""
    );

    /** Sygnały zagubienia lub pilnej potrzeby wsparcia. */
    private static final List<String> REASSURE = RuleEmotionDetector.entries(
        """
            pomocy
            nie wiem
            zgubil
            nie moge
            prosze pomoz
            pilne
            utkn
            obawiam
            nie potrafie"""
    );

    /**
     * Wykrywa frustrację, ironię oraz potrzebę spokojnego wsparcia na podstawie reguł Fazy A.
     *
     * @param text Rozpoznany albo wpisany tekst użytkownika
     * @return Sygnał emocji i proponowany ton odpowiedzi
     */
    public EmotionSignal detect(final String text) {
        final String clean = new SpeechNormalizer(text).normalized();
        final boolean ironic = RuleEmotionDetector.hasAny(clean, RuleEmotionDetector.POSITIVE)
            && RuleEmotionDetector.hasAny(clean, RuleEmotionDetector.FAILURE);
        final boolean frustrated = ironic
            || RuleEmotionDetector.hasAny(clean, RuleEmotionDetector.FRUSTRATION);
        final ResponseTone tone;
        if (frustrated) {
            tone = ResponseTone.CALM;
        } else if (RuleEmotionDetector.hasAny(clean, RuleEmotionDetector.REASSURE)) {
            tone = ResponseTone.REASSURING;
        } else {
            tone = ResponseTone.NEUTRAL;
        }
        return new EmotionSignal(tone, frustrated, ironic);
    }

    private static boolean hasAny(final String text, final List<String> cues) {
        return cues.stream().anyMatch(text::contains);
    }

    private static List<String> entries(final String block) {
        return List.of(RuleEmotionDetector.LINES.split(block, -1));
    }
}
