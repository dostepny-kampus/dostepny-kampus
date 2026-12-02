/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.model.dialogue

/**
 * Ton odpowiedzi dobrany przez silnik dialogu na podstawie emocji wypowiedzi.
 *
 * Wymagania: US4.2, US4.3
 */
public enum class DialogueTone {
    /** Rzeczowy ton domyślny. */
    NEUTRAL,

    /** Spokojny ton dla frustracji lub ironii. */
    CALM,

    /** Uspokajający ton przy niepewności lub prośbie o pomoc. */
    REASSURING,
}

/**
 * Stan maszyny dialogu zwrócony po przetworzeniu tury.
 *
 * Wymagania: US4.2, US4.3
 */
public enum class DialogueState {
    /** Oczekuje na kolejną wypowiedź. */
    LISTENING,

    /** Prosi o potwierdzenie wykrytego slotu. */
    CONFIRMING_SLOT,

    /** Prosi o doprecyzowanie jednej z opcji. */
    DISAMBIGUATING,

    /** Prosi o powtórzenie niejasnej wypowiedzi. */
    REPAIR,

    /** Wymaga zalogowania przed zgłoszeniem bariery. */
    SIGN_IN_REQUIRED,

    /** Przekierowuje do formularza zgłoszenia. */
    FALLBACK,

    /** Zakończył bieżące zadanie. */
    COMPLETED,
}

/**
 * Czynność interfejsu aplikacji polecona przez serwer po turze dialogu.
 *
 * Wymagania: US4.2, US4.3, US18.2, US19.1
 */
public sealed interface DialogueAction {
    /** Pozostaje w arkuszu rozmowy bez przełączania ekranu. */
    public data object StayInSheet : DialogueAction

    /**
     * Zbliża mapę na wskazany budynek.
     *
     * @property buildingSymbol symbol budynku
     */
    public data class FocusBuilding(val buildingSymbol: String) : DialogueAction

    /**
     * Otwiera kartę wskazanego budynku.
     *
     * @property buildingSymbol symbol budynku
     */
    public data class OpenBuildingCard(val buildingSymbol: String) : DialogueAction

    /**
     * Otwiera kartę polecanego wejścia do budynku.
     *
     * @property buildingSymbol symbol budynku
     * @property entranceId identyfikator wejścia
     */
    public data class OpenEntrance(val buildingSymbol: String, val entranceId: String) : DialogueAction

    /**
     * Otwiera kartę wskazanej sali na planie piętra.
     *
     * @property buildingSymbol symbol budynku
     * @property roomId identyfikator sali
     * @property roomNumber numer sali
     */
    public data class OpenRoomCard(val buildingSymbol: String, val roomId: String, val roomNumber: String) :
        DialogueAction

    /**
     * Uruchamia aparat dla szybkiego zgłoszenia bariery.
     *
     * @property buildingSymbol symbol budynku
     * @property barrierGroup grupa barier
     */
    public data class RequestPhoto(val buildingSymbol: String, val barrierGroup: String) : DialogueAction

    /**
     * Zapisuje szybkie zgłoszenie bariery z podsumowaniem z dialogu.
     *
     * @property buildingSymbol symbol budynku
     * @property barrierGroup grupa barier
     * @property note krótki opis bariery
     */
    public data class SaveQuickReport(val buildingSymbol: String, val barrierGroup: String, val note: String) :
        DialogueAction

    /** Otwiera logowanie przed utworzeniem zgłoszenia. */
    public data object RequireSignIn : DialogueAction

    /**
     * Otwiera pełny formularz zgłoszenia z uzupełnionym kontekstem.
     *
     * @property buildingSymbol symbol budynku
     * @property barrierGroup grupa barier
     */
    public data class FallbackToReportForm(val buildingSymbol: String, val barrierGroup: String) : DialogueAction

    /** Otwiera ekran pomocy z listą komend głosowych. */
    public data object OpenHelp : DialogueAction
}

/**
 * Kompletna odpowiedź serwera na jedną turę dialogu.
 *
 * Wymagania: US4.2, US4.3, US19.1
 *
 * @property sessionId identyfikator aktywnej sesji rozmowy
 * @property transcript rozpoznany lub wpisany tekst użytkownika
 * @property replyText odpowiedź wyświetlana w arkuszu rozmowy
 * @property ttsText odpowiedź znormalizowana do odczytu głosowego
 * @property audioBase64 opcjonalne nagranie WAV w Base64; puste, gdy brak syntezy serwera
 * @property tone dobrany ton odpowiedzi
 * @property state stan maszyny dialogu
 * @property chips etykiety podpowiedzi szybkiego wyboru
 * @property action czynność aplikacji do wykonania po turze
 */
public data class DialogueTurn(
    val sessionId: String,
    val transcript: String,
    val replyText: String,
    val ttsText: String,
    val audioBase64: String = "",
    val tone: DialogueTone,
    val state: DialogueState,
    val chips: List<String>,
    val action: DialogueAction,
)

/**
 * Pojedyncza wymiana użytkownika i asystenta z historii sesji.
 *
 * @property user wypowiedź użytkownika
 * @property reply odpowiedź asystenta
 */
public data class DialogueExchange(val user: String, val reply: String)

/**
 * Historia bieżącej rozmowy właściciela pobrana z serwera.
 *
 * Wymagania: US4.2, NFR-57
 *
 * @property sessionId identyfikator aktywnej sesji; pusty, gdy brak sesji
 * @property exchanges ostatnie wymiany bieżącej rozmowy
 */
public data class DialogueTranscript(val sessionId: String = "", val exchanges: List<DialogueExchange>)
