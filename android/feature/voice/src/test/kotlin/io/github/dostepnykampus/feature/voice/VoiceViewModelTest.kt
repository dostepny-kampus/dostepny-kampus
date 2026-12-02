/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.data.dialogue.VoiceDialogue
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.model.dialogue.DialogueAction
import io.github.dostepnykampus.core.model.dialogue.DialogueExchange
import io.github.dostepnykampus.core.model.dialogue.DialogueState
import io.github.dostepnykampus.core.model.dialogue.DialogueTone
import io.github.dostepnykampus.core.model.dialogue.DialogueTranscript
import io.github.dostepnykampus.core.model.dialogue.DialogueTurn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Testy modelu widoku [VoiceViewModel]: tekst bez mikrofonu, audio, historia, reset i błędy sieci.
 *
 * Wymagania: US4.2, US4.3, US19.1, NFR-57
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VoiceViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp(): Unit = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown(): Unit = Dispatchers.resetMain()

    @Test
    fun loadsHistoryAndResetsSession() =
        runTest(dispatcher) {
            val exchange = DialogueExchange(user = "Cześć", reply = "Hej")
            val history = DialogueTranscript(sessionId = "s-1", exchanges = listOf(exchange))
            val dialogue = FakeVoiceDialogue(history = history)
            val vm = viewModel(dialogue)
            vm.loadCurrent()
            advanceUntilIdle()
            assertEquals(2, vm.uiState.value.entries.size, "historia powinna wczytać parę wymiany")
            vm.resetConversation()
            advanceUntilIdle()
            assertEquals(emptyList<ChatEntry>(), vm.uiState.value.entries, "reset czyści dymki")
            assertEquals(1, dialogue.resetCalls, "reset wywołuje DELETE /voice/turns/current")
        }

    @Test
    fun sendsTextAndEmitsRoomAction() =
        runTest(dispatcher) {
            val roomAction = DialogueAction.OpenRoomCard(buildingSymbol = "C-1", roomId = "r-329", roomNumber = "329")
            val turn = sampleTurn(roomAction)
            val dialogue = FakeVoiceDialogue(turnReply = ServerReply.Ok(turn))
            val vm = viewModel(dialogue)
            vm.sendText("Sala 329", screenBuilding = "C-1")
            vm.sendText("Powtórne naciśnięcie", screenBuilding = "C-1")
            advanceUntilIdle()
            val state = vm.uiState.value
            assertEquals(1, dialogue.textCalls, "podwójne naciśnięcie wysyła jedną turę")
            assertEquals(roomAction, state.pendingAction, "akcja otwarcia sali")
            assertEquals(2, state.entries.size, "wpis użytkownika i odpowiedź asystenta")
            vm.consumeAction()
            assertNull(vm.uiState.value.pendingAction, "akcja wyczyszczona po wykonaniu")
        }

    @Test
    fun handlesSilenceAndHttpErrors() =
        runTest(dispatcher) {
            val vmSilent = viewModel(FakeVoiceDialogue(), recorded = ShortArray(0))
            vmSilent.recordTurn()
            advanceUntilIdle()
            assertEquals(VoiceError.NO_SPEECH, vmSilent.uiState.value.error, "cisza daje NO_SPEECH")

            val vmOffline = viewModel(FakeVoiceDialogue(turnReply = ServerReply.Offline))
            vmOffline.sendText("Pomoc")
            advanceUntilIdle()
            assertEquals(VoiceError.OFFLINE, vmOffline.uiState.value.error, "brak sieci daje OFFLINE")

            val vmLimited = viewModel(FakeVoiceDialogue(turnReply = ServerReply.Fault(429)))
            vmLimited.sendText("Pomoc")
            advanceUntilIdle()
            assertEquals(VoiceError.RATE_LIMITED, vmLimited.uiState.value.error, "429 daje RATE_LIMITED")
        }

    private fun viewModel(dialogue: VoiceDialogue, recorded: ShortArray = shortArrayOf(1, 2)): VoiceViewModel =
        VoiceViewModel(dialogue = dialogue, recorder = { recorded })

    private fun sampleTurn(action: DialogueAction) =
        DialogueTurn(
            sessionId = "s-9",
            transcript = "Sala 329",
            replyText = "Sala 329 na 3 piętrze.",
            ttsText = "Sala trzysta dwadzieścia dziewięć.",
            tone = DialogueTone.NEUTRAL,
            state = DialogueState.COMPLETED,
            chips = listOf("Wejście"),
            action = action,
        )

    private class FakeVoiceDialogue(
        private val turnReply: ServerReply<DialogueTurn> = ServerReply.Offline,
        private val history: DialogueTranscript = DialogueTranscript(exchanges = emptyList()),
    ) : VoiceDialogue {
        var textCalls = 0
            private set
        var resetCalls = 0
            private set

        override suspend fun sendText(text: String, sessionId: String?, screenBuilding: String?, wantAudio: Boolean) =
            turnReply.also { textCalls++ }

        override suspend fun sendAudio(
            samples: ShortArray,
            sessionId: String?,
            screenBuilding: String?,
            wantAudio: Boolean,
        ) = turnReply

        override suspend fun current(): ServerReply<DialogueTranscript> = ServerReply.Ok(history)

        override suspend fun reset(): ServerReply<Unit> = ServerReply.Ok(Unit).also { resetCalls++ }
    }
}
