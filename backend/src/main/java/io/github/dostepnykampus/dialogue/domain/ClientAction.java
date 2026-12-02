/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.domain;

/**
 * Zamknięta lista czynności wykonywanych przez cienkiego klienta po turze dialogu.
 *
 * <p>Wymagania: US4.2, US4.3, US18.2, US19.1, BR-8, BR-25</p>
 *
 * @since 0.1.0
 */
public sealed interface ClientAction
    permits ClientAction.StayInSheet,
        ClientAction.FocusBuilding,
        ClientAction.OpenBuildingCard,
        ClientAction.OpenEntrance,
        ClientAction.OpenRoomCard,
        ClientAction.RequestPhoto,
        ClientAction.SaveQuickReport,
        ClientAction.RequireSignIn,
        ClientAction.FallbackToReportForm,
        ClientAction.OpenHelp {

    /**
     * Pozostaje w otwartym arkuszu asystenta bez nawigacji.
     *
     * @since 0.1.0
     */
    record StayInSheet() implements ClientAction {
    }

    /**
     * Przesuwa kamerę mapy na wskazany budynek.
     *
     * @param symbol Symbol budynku, np. {@code C-13}
     * @since 0.1.0
     */
    record FocusBuilding(String symbol) implements ClientAction {
    }

    /**
     * Otwiera kartę wskazanego budynku.
     *
     * @param symbol Symbol budynku, np. {@code C-13}
     * @since 0.1.0
     */
    record OpenBuildingCard(String symbol) implements ClientAction {
    }

    /**
     * Skupia mapę i otwiera szczegóły polecanego wejścia budynku.
     *
     * @param symbol Symbol budynku
     * @param entrance Identyfikator wybranego wejścia
     * @since 0.1.0
     */
    record OpenEntrance(String symbol, String entrance) implements ClientAction {
    }

    /**
     * Otwiera kartę wskazanej sali w budynku.
     *
     * @param symbol Symbol budynku
     * @param room Identyfikator sali
     * @param number Numer sali wyświetlany użytkownikowi
     * @since 0.1.0
     */
    record OpenRoomCard(String symbol, String room, String number) implements ClientAction {
    }

    /**
     * Prosi klienta o wykonanie zdjęcia aparatem w formularzu zgłoszenia V4.
     *
     * @param symbol Symbol budynku albo pusty napis
     * @param group Kod grupy barier albo pusty napis
     * @since 0.1.0
     */
    record RequestPhoto(String symbol, String group) implements ClientAction {
    }

    /**
     * Zwraca propozycję pól do zapisu szybkiego zgłoszenia w kolejce offline telefonu.
     *
     * @param symbol Symbol budynku albo pusty napis
     * @param group Kod grupy barier
     * @param note Zwięzły opis bariery
     * @since 0.1.0
     */
    record SaveQuickReport(String symbol, String group, String note) implements ClientAction {
    }

    /**
     * Kieruje niezalogowanego gościa do ekranu logowania przed zgłoszeniem bariery.
     *
     * @since 0.1.0
     */
    record RequireSignIn() implements ClientAction {
    }

    /**
     * Przełącza na natywny formularz zgłoszenia V4 ze wstępnie wypełnionymi polami.
     *
     * @param symbol Symbol budynku albo pusty napis
     * @param group Kod grupy barier albo pusty napis
     * @since 0.1.0
     */
    record FallbackToReportForm(String symbol, String group) implements ClientAction {
    }

    /**
     * Otwiera ekran pomocy aplikacji.
     *
     * @since 0.1.0
     */
    record OpenHelp() implements ClientAction {
    }
}
