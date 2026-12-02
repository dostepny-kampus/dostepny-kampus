/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import java.util.UUID;

/**
 * Zlecenie przetworzenia pojedynczej tury dialogu przekazywane z warstwy sieciowej.
 *
 * <p>Wymagania: US4.2, US4.3, US19.1, BR-8, NFR-57</p>
 *
 * @param session Identyfikator sesji dialogu (istniejący albo świeżo wylosowany)
 * @param owner Identyfikator zalogowanego konta z tokenu JWT albo pusty napis dla gościa
 * @param signedin Prawda, gdy użytkownik jest zalogowany
 * @param screen Symbol budynku aktualnie otwartego na ekranie albo pusty napis
 * @param wantaudio Prawda, gdy odpowiedź ma zawierać zsyntetyzowane audio WAV
 * @param source Tekst albo nagranie WAV użytkownika
 * @since 0.1.0
 */
public record TurnCommand(
    UUID session,
    String owner,
    boolean signedin,
    String screen,
    boolean wantaudio,
    TurnSource source
) {
}
