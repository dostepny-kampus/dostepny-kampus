/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.policy;

import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import java.util.List;

/**
 * Decyzja polityki dialogu po przetworzeniu pojedynczej tury rozmowy.
 *
 * <p>Wymagania: US4.2, US4.3, NFR-42</p>
 *
 * @param session Zaktualizowany stan sesji dialogu
 * @param state Nowy stan maszyny dialogu
 * @param action Czynność do wykonania przez klienta
 * @param tone Dobrany ton odpowiedzi z uwzględnieniem pamięci emocji
 * @param topic Temat komunikatu dla warstwy NLG
 * @param target Główny parametr odpowiedzi (np. symbol budynku albo sala)
 * @param chips Podpowiedzi szybkiego wyboru
 * @since 0.1.0
 */
public record TurnDecision(
    DialogSession session,
    DialogState state,
    ClientAction action,
    ResponseTone tone,
    PromptTopic topic,
    String target,
    List<String> chips
) {

    /**
     * Utrwala niemutowalną listę podpowiedzi.
     *
     * @param session Zaktualizowany stan sesji dialogu
     * @param state Nowy stan maszyny dialogu
     * @param action Czynność do wykonania przez klienta
     * @param tone Dobrany ton odpowiedzi
     * @param topic Temat komunikatu dla warstwy NLG
     * @param target Główny parametr odpowiedzi
     * @param chips Podpowiedzi szybkiego wyboru
     */
    public TurnDecision {
        chips = List.copyOf(chips);
    }
}
