/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.policy;

import io.github.dostepnykampus.dialogue.emotion.EmotionSignal;
import io.github.dostepnykampus.dialogue.nlu.ParsedUtterance;

/**
 * Wejście pojedynczej tury dla deterministycznej polityki dialogu.
 *
 * <p>Wymagania: US4.2, US4.3, BR-8</p>
 *
 * @param parsed Sparsowana intencja i sloty wypowiedzi
 * @param emotion Sygnał emocjonalny wypowiedzi
 * @param confidence Pewność transkrypcji z przedziału od zera do jednego
 * @param signedin Czy osoba jest zalogowana (prawda pozwala na zgłoszenie bariery)
 * @since 0.1.0
 */
public record TurnInput(
    ParsedUtterance parsed,
    EmotionSignal emotion,
    double confidence,
    boolean signedin
) {
}
