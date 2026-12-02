/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.emotion;

/**
 * Wynik analizy emocji wypowiedzi bez wartości pustych.
 *
 * <p>Wymagania: US4.2, NFR-42</p>
 *
 * @param tone Zalecany ton odpowiedzi asystenta
 * @param frustrated Czy wykryto frustrację lub niezadowolenie
 * @param ironic Czy wykryto ironię (słowo pozytywne przy opisie awarii albo bariery)
 * @since 0.1.0
 */
public record EmotionSignal(ResponseTone tone, boolean frustrated, boolean ironic) {
}
