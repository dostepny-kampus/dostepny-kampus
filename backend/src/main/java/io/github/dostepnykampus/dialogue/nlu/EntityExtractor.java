/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import java.util.Set;

/**
 * Wieloslotowy ekstraktor encji łączący normalizację polską z rozpoznawaniem symbolu budynku,
 * numeru sali, grupy barier oraz potwierdzeń frazowych w jednym przebiegu.
 *
 * <p>Wymagania: US4.2, US4.3, NFR-42</p>
 *
 * @param buildings Ekstraktor symbolu i aliasu budynku
 * @param rooms Ekstraktor numeru sali
 * @param barriers Ekstraktor grupy barier
 * @param confirms Ekstraktor potwierdzeń frazowych
 * @since 0.1.0
 */
public record EntityExtractor(
    BuildingExtractor buildings,
    RoomExtractor rooms,
    BarrierGroupExtractor barriers,
    ConfirmationExtractor confirms
) {

    /**
     * Buduje ekstraktor z domyślnymi komponentami dla podanego katalogu symboli budynków.
     *
     * @param symbols Dozwolone symbole budynków kampusu
     */
    public EntityExtractor(final Set<String> symbols) {
        this(
            new BuildingExtractor(symbols),
            new RoomExtractor(),
            new BarrierGroupExtractor(),
            new ConfirmationExtractor()
        );
    }

    /**
     * Normalizuje surową wypowiedź i zwraca wszystkie rozpoznane sloty naraz.
     *
     * @param raw Surowy tekst wypowiedzi po ASR albo z pola tekstowego
     * @return Zestaw rozpoznanych slotów bez {@code null}
     */
    public ExtractedSlots extract(final String raw) {
        final String text = new SpeechNormalizer(raw).normalized();
        return new ExtractedSlots(
            this.buildings.extract(text),
            this.rooms.extract(text),
            this.barriers.extract(text),
            this.confirms.extract(text)
        );
    }
}
