/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.emotion;

/**
 * Port domenowy rozpoznawania emocji i doboru tonu odpowiedzi asystenta.
 * Pozwala podmienić deterministyczne reguły Fazy A na opcjonalny serwis NLP Fazy B.
 *
 * <p>Wymagania: US4.2, NFR-42</p>
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface EmotionDetector {

    /**
     * Ocenia emocje i dobiera zalecany ton dla surowej wypowiedzi.
     *
     * @param text Surowy tekst wypowiedzi po ASR albo z pola tekstowego
     * @return Rozpoznany sygnał emocjonalny
     */
    EmotionSignal detect(String text);
}
