/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.nlg.GeneratedReply;
import java.util.List;
import java.util.UUID;

/**
 * Kompletny wynik pojedynczej tury dialogu zwracany klientowi w jednym żądaniu.
 *
 * <p>Wymagania: US4.2, US4.3, NFR-42</p>
 *
 * @param session Identyfikator sesji dialogu
 * @param transcript Rozpoznana albo wpisana treść wypowiedzi użytkownika
 * @param reply Para tekstu wyświetlanego i znormalizowanego dla syntezy mowy
 * @param audio Zakodowane Base64 nagranie WAV z syntezy mowy albo pusty napis
 * @param tone Dobrany ton odpowiedzi
 * @param state Nowy stan maszyny dialogu
 * @param chips Podpowiedzi szybkiego wyboru
 * @param action Czynność nawigacyjna albo formularzowa dla klienta
 * @since 0.1.0
 */
public record TurnOutcome(
    UUID session,
    String transcript,
    GeneratedReply reply,
    String audio,
    ResponseTone tone,
    DialogState state,
    List<String> chips,
    ClientAction action
) {

    /**
     * Utrwala niemutowalną listę podpowiedzi.
     *
     * @param session Identyfikator sesji dialogu
     * @param transcript Rozpoznana albo wpisana treść wypowiedzi
     * @param reply Para tekstu ekranowego i TTS
     * @param audio Zakodowane Base64 nagranie WAV albo pusty napis
     * @param tone Dobrany ton odpowiedzi
     * @param state Nowy stan maszyny dialogu
     * @param chips Podpowiedzi szybkiego wyboru
     * @param action Czynność klienta
     */
    public TurnOutcome {
        chips = List.copyOf(chips);
    }
}
