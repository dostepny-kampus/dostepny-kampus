/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.policy;

/**
 * Temat odpowiedzi wybierany przez politykę dialogu dla generatora komunikatów NLG.
 *
 * <p>Wymagania: US4.2, US4.3, NFR-42</p>
 *
 * @since 0.1.0
 */
public enum PromptTopic {

    /** Prośba o powtórzenie po ciszy albo niskiej pewności. */
    ASK_CLARIFY,
    /** Przełączenie na formularz zgłoszenia po dwóch nieudanych próbach. */
    FALLBACK_FORM,
    /** Jawne potwierdzenie niepewnej wartości. */
    CONFIRM_SLOT,
    /** Wybór jednej spośród kilku dopasowanych wartości. */
    DISAMBIGUATE,
    /** Wymagane logowanie przed zgłoszeniem bariery. */
    SIGN_IN_REPORT,
    /** Prośba o zdjęcie bariery przed zapisem zgłoszenia. */
    REPORT_PHOTO,
    /** Dopytanie o rodzaj zgłaszanej bariery. */
    REPORT_BARRIER,
    /** Wskazanie sali w budynku. */
    FIND_ROOM,
    /** Wskazanie zalecanego wejścia do budynku. */
    FIND_ENTRANCE,
    /** Zestawienie aktywnych barier budynku. */
    CHECK_BARRIERS,
    /** Informacja o windzie i toalecie w budynku. */
    CHECK_FACILITY,
    /** Otwarcie karty budynku. */
    OPEN_BUILDING,
    /** Dopytanie o symbol budynku przy braku kontekstu. */
    NEED_BUILDING,
    /** Potwierdzenie wykonania operacji. */
    CONFIRMED,
    /** Odmowa i prośba o korektę. */
    REJECTED,
    /** Otwarcie pomocy asystenta. */
    OPEN_HELP,
    /** Odmowa dla prośby spoza zakresu aplikacji. */
    OUT_OF_SCOPE
}
