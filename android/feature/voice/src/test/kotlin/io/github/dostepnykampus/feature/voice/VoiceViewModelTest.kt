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
import io.github.dostepnykampus.feature.voice.speech.AudioClipPlayer
import io.github.dostepnykampus.feature.voice.speech.DialogueTurnAudio
import io.github.dostepnykampus.feature.voice.speech.SuspendingSpeechOutput
import io.github.dostepnykampus.feature.voice.speech.VoiceRecorder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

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
    fun handlesSilenceAndOffline() =
        runTest(dispatcher) {
            val vmSilent = viewModel(FakeVoiceDialogue(), recorded = ShortArray(0))
            vmSilent.recordTurn()
            advanceUntilIdle()
            assertEquals(VoiceError.NO_SPEECH, vmSilent.uiState.value.error, "cisza daje NO_SPEECH")

            val vmOffline = viewModel(FakeVoiceDialogue(turnReply = ServerReply.Offline))
            vmOffline.sendText("Pomoc")
            advanceUntilIdle()
            assertEquals(VoiceError.OFFLINE, vmOffline.uiState.value.error, "brak sieci daje OFFLINE")
        }

    @Test
    fun waitsForSpeechBeforeStartingMicrophone() =
        runTest(dispatcher) {
            val spoken = CompletableDeferred<Boolean>()
            var recordings = 0
            val recorder = VoiceRecorder {
                recordings++
                shortArrayOf(1, 2)
            }
            val dialogue = FakeVoiceDialogue(turnReply = ServerReply.Ok(sampleTurn(DialogueAction.StayInSheet)))
            val playback = audio(recorder) { spoken.await() }
            val vm = VoiceViewModel(dialogue = dialogue, recorder = recorder, audio = playback)

            vm.sendText("Sala 329")
            runCurrent()
            assertEquals(VoicePhase.SPEAKING, vm.uiState.value.phase)
            vm.recordTurn()
            runCurrent()
            assertEquals(0, recordings)

            spoken.complete(true)
            advanceUntilIdle()
            assertEquals(1, recordings)
            assertEquals(VoicePhase.IDLE, vm.uiState.value.phase)
        }

    private fun viewModel(dialogue: VoiceDialogue, recorded: ShortArray = shortArrayOf(1, 2)): VoiceViewModel {
        val recorder = VoiceRecorder { recorded }
        return VoiceViewModel(dialogue = dialogue, recorder = recorder, audio = audio(recorder) { false })
    }

    private fun audio(recorder: VoiceRecorder, speak: suspend () -> Boolean): DialogueTurnAudio {
        val clip =
            object : AudioClipPlayer {
                override suspend fun playWav(wavBytes: ByteArray): Boolean = false

                override fun stop() = Unit
            }
        val tts =
            object : SuspendingSpeechOutput {
                override suspend fun speakAndAwait(text: String): Boolean = speak()

                override fun stop() = Unit
            }
        return DialogueTurnAudio(reader = { false }, clipPlayer = clip, tts = tts, recorder = recorder)
    }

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
