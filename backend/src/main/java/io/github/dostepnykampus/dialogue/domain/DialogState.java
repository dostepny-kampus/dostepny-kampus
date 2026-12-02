/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.domain;

/**
 * Stan deterministycznej maszyny dialogu głosowego zwracany do klienta.
 *
 * <p>Wymagania: US4.2, US4.3, US19.1</p>
 *
 * @since 0.1.0
 */
public enum DialogState {

    /** Asystent oczekuje na kolejną wypowiedź. */
    LISTENING,

    /** Asystent prosi o jawne potwierdzenie rozpoznanego slotu albo zgłoszenia. */
    CONFIRMING_SLOT,

    /** Asystent prosi o wybór jednej spośród kilku dopasowanych wartości. */
    DISAMBIGUATING,

    /** Asystent prosi o powtórzenie po ciszy albo niskiej pewności rozpoznania. */
    REPAIR,

    /** Intencja zgłoszenia bariery wymaga zalogowania. */
    SIGN_IN_REQUIRED,

    /** Po dwóch nieudanych próbach asystent przełącza na natywny formularz V4. */
    FALLBACK,

    /** Tura zakończyła się gotową odpowiedzią albo czynnością na ekranie. */
    COMPLETED
}
