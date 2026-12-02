/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.dialogue

import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.data.server.toReply
import io.github.dostepnykampus.core.model.dialogue.DialogueTranscript
import io.github.dostepnykampus.core.model.dialogue.DialogueTurn
import io.github.dostepnykampus.core.network.dialogue.VoiceTurnsApi

/**
 * Repozytorium rozmowy głosowej i tekstowej z silnikiem dialogu na serwerze.
 *
 * Wymagania: US4.2, US4.3, US19.1, NFR-57
 */
public interface VoiceDialogue {
    /**
     * Wysyła wypowiedź tekstową [text] do silnika dialogu i zwraca kompletną turę odpowiedzi.
     *
     * @param text treść wypowiedzi użytkownika
     * @param sessionId opcjonalny identyfikator bieżącej sesji
     * @param screenBuilding opcjonalny symbol budynku widocznego na ekranie
     * @param wantAudio czy serwer ma dołączyć nagranie WAV odpowiedzi
     */
    public suspend fun sendText(
        text: String,
        sessionId: String? = null,
        screenBuilding: String? = null,
        wantAudio: Boolean = false,
    ): ServerReply<DialogueTurn>

    /**
     * Wysyła nagranie PCM 16 bitów, 16 kHz, mono ([samples]) do silnika dialogu i zwraca turę odpowiedzi.
     *
     * @param samples próbki nagrania mowy
     * @param sessionId opcjonalny identyfikator bieżącej sesji
     * @param screenBuilding opcjonalny symbol budynku widocznego na ekranie
     * @param wantAudio czy serwer ma dołączyć nagranie WAV odpowiedzi
     */
    public suspend fun sendAudio(
        samples: ShortArray,
        sessionId: String? = null,
        screenBuilding: String? = null,
        wantAudio: Boolean = true,
    ): ServerReply<DialogueTurn>

    /** Pobiera historię bieżącej rozmowy zalogowanego użytkownika. */
    public suspend fun current(): ServerReply<DialogueTranscript>

    /** Resetuje bieżącą sesję rozmowy po stronie serwera. */
    public suspend fun reset(): ServerReply<Unit>
}

/** Implementacja [VoiceDialogue] wywołująca [VoiceTurnsApi] i zamieniająca wynik na [ServerReply]. */
internal class NetworkVoiceDialogue(private val api: VoiceTurnsApi) : VoiceDialogue {
    override suspend fun sendText(
        text: String,
        sessionId: String?,
        screenBuilding: String?,
        wantAudio: Boolean,
    ): ServerReply<DialogueTurn> =
        api
            .sendText(
                text = text,
                sessionId = sessionId,
                screenBuilding = screenBuilding,
                wantAudio = wantAudio,
            ).toReply { it }

    override suspend fun sendAudio(
        samples: ShortArray,
        sessionId: String?,
        screenBuilding: String?,
        wantAudio: Boolean,
    ): ServerReply<DialogueTurn> =
        api
            .sendAudio(
                samples = samples,
                sessionId = sessionId,
                screenBuilding = screenBuilding,
                wantAudio = wantAudio,
            ).toReply { it }

    override suspend fun current(): ServerReply<DialogueTranscript> = api.current().toReply { it }

    override suspend fun reset(): ServerReply<Unit> = api.reset().toReply {}
}
