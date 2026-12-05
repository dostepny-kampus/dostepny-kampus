/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room;

/**
 * Podział konturu wspólnego dla kilku budynków szczegółowych z pomieszczeniami.
 *
 * <p>Wymagania: US16.1, NFR-40</p>
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface SharedOutlines {

    /**
     * Dzieli każdy kontur wspólny dla co najmniej dwóch budynków szczegółowych z pomieszczeniami
     * na rozłączne części, które sumują się do konturu, a wejście zostaje przy budynku, którego
     * część jest od niego najbliżej. Budynki bez pomieszczeń zostają bez zmian, a ponowne
     * wywołanie niczego nie zmienia.
     */
    void split();
}
