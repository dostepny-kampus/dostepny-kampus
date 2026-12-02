/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

/**
 * Zamknięta lista 11 intencji deterministycznego silnika dialogu głosowego.
 *
 * <p>Wymagania: US4.2, US4.3, US18.2, BR-25</p>
 *
 * @since 0.1.0
 */
public enum Intent {

    /** Wyszukanie sali i trasy wewnętrznej w budynku. */
    FIND_ROOM,

    /** Otwarcie karty lub skupienie mapy na budynku. */
    OPEN_BUILDING,

    /** Wyszukanie najlepszego lub bezprogowego wejścia do budynku. */
    FIND_ENTRANCE,

    /** Sprawdzenie aktywnych barier dostępności w budynku. */
    CHECK_BARRIERS,

    /** Sprawdzenie dostępności windy albo toalety w budynku. */
    CHECK_LIFT_TOILET,

    /** Zgłoszenie nowej bariery lub awarii dostępności. */
    REPORT_BARRIER,

    /** Potwierdzenie propozycji albo wysłania. */
    CONFIRM_YES,

    /** Odmowa lub poprawka propozycji. */
    CONFIRM_NO,

    /** Otwarcie pomocy i listy możliwości asystenta. */
    OPEN_HELP,

    /** Zapytanie spoza zakresu aplikacji (np. komunikacja miejska, plan zajęć). */
    OUT_OF_SCOPE,

    /** Nierozpoznana wypowiedź albo cisza. */
    UNKNOWN
}
