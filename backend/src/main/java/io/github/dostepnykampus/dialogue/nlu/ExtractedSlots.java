/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import io.github.dostepnykampus.dialogue.domain.SlotResolution;

/**
 * Zestaw slotów wyodrębnionych jednocześnie z jednej wypowiedzi.
 *
 * <p>Wymagania: US4.2, US4.3</p>
 *
 * @param building Rozpoznany symbol budynku
 * @param room Rozpoznany numer sali
 * @param barrier Rozpoznana grupa barier
 * @param confirmation Rozpoznane potwierdzenie frazowe
 * @since 0.1.0
 */
public record ExtractedSlots(
    SlotResolution<String> building,
    SlotResolution<String> room,
    SlotResolution<BarrierGroupTag> barrier,
    SlotResolution<Confirmation> confirmation
) {
}
