/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.model.dialogue

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Testy domyślnych wartości i wariantów modeli domeny dialogu.
 *
 * Wymagania: US4.2, US4.3
 */
class DialogueModelsTest {
    @Test
    fun defaultsOptionalAudioAndSessionToEmpty() {
        val turn =
            DialogueTurn(
                sessionId = "s-1",
                transcript = "Sala 329",
                replyText = "Sala 329 na 3 piętrze.",
                ttsText = "Sala trzysta dwadzieścia dziewięć.",
                tone = DialogueTone.NEUTRAL,
                state = DialogueState.COMPLETED,
                chips = listOf("Wejście"),
                action = DialogueAction.OpenRoomCard(buildingSymbol = "C-1", roomId = "r-329", roomNumber = "329"),
            )
        val transcript = DialogueTranscript(exchanges = listOf(DialogueExchange(user = "Hej", reply = "W czym pomóc?")))
        assertEquals("", turn.audioBase64, "domyślne audio Base64 jest puste")
        assertEquals("", transcript.sessionId, "domyślny identyfikator sesji historii jest pusty")
        assertEquals(3, DialogueTone.entries.size, "liczba tonów odpowiedzi")
        assertEquals(7, DialogueState.entries.size, "liczba stanów maszyny dialogu")
    }
}
