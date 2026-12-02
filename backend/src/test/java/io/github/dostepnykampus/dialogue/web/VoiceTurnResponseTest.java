/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.web;

import io.github.dostepnykampus.dialogue.application.TurnOutcome;
import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.nlg.GeneratedReply;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Testy mapowania i płaskiej serializacji JSON kontraktów HTTP ({@link VoiceTurnResponse}
 * i {@link DialogueHistoryResponse}).
 *
 * @since 0.1.0
 */
final class VoiceTurnResponseTest {

    @Test
    void serializesTurnResponseFlatOmitsBlankAudioAndMapsHistory() {
        final UUID id = UUID.fromString("12121212-1212-1212-1212-121212121212");
        final String silent = JsonMapper.builder().build().writeValueAsString(
            VoiceTurnResponse.from(
                new TurnOutcome(
                    id, "Czy w C-13 są bariery?",
                    new GeneratedReply("Brak barier.", "Brak barier."),
                    "", ResponseTone.NEUTRAL, DialogState.COMPLETED,
                    List.of("Sprawdź wejście"), new ClientAction.OpenEntrance("C-13", "e-2")
                )
            )
        );
        Assertions.assertEquals(
            List.of(true, false, true, 1, 0),
            List.of(
                silent.contains("\"replyText\":\"Brak barier.\""),
                silent.contains("audioBase64"),
                silent.contains("\"type\":\"OPEN_ENTRANCE\""),
                DialogueHistoryResponse.from(
                    new DialogSession(id, "u-1").withExchange("Hej", "Cześć")
                ).exchanges().size(),
                DialogueHistoryResponse.empty().exchanges().size()
            ),
            "Odpowiedź HTTP powinna serializować pola płasko i pomijać puste audio"
        );
    }
}
