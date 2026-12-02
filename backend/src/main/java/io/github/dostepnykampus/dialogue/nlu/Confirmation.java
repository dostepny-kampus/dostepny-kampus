/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

/**
 * Potwierdzenie lub zaprzeczenie rozpoznane w wypowiedzi.
 *
 * <p>Wymagania: US4.2, US4.3</p>
 *
 * @since 0.1.0
 */
public enum Confirmation {

    /** Potwierdzenie propozycji albo wysłania. */
    YES,

    /** Odmowa lub poprawka propozycji. */
    NO
}
