/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.dialogue.VoiceDialogue
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.model.dialogue.DialogueAction
import io.github.dostepnykampus.core.model.dialogue.DialogueTurn
import io.github.dostepnykampus.feature.voice.speech.DialogueTurnAudio
import io.github.dostepnykampus.feature.voice.speech.VoiceRecorder
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Utrzymuje stan rozmowy, wysyła tekst lub nagranie i udostępnia akcję zwróconą przez serwer.
 *
 * Wymagania: US4.2, US4.3, US19.1, NFR-19, NFR-57
 */
@HiltViewModel
class VoiceViewModel
    @Inject
    constructor(
        private val dialogue: VoiceDialogue,
        private val recorder: VoiceRecorder,
        private val audio: DialogueTurnAudio,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(VoiceUiState())
        private var isHistoryLoaded = false
        private var speechJob: Job? = null
        private var recordAfterSpeech: (() -> Unit)? = null

        private val activeSessionId: String?
            get() = mutableState.value.sessionId.ifBlank { null }

        /** Stan bieżącej rozmowy. */
        val uiState: StateFlow<VoiceUiState> = mutableState.asStateFlow()

        /** Odtwarza historię aktywnej rozmowy zalogowanego użytkownika. */
        fun loadCurrent() {
            if (isHistoryLoaded) return
            runOperation(VoicePhase.THINKING) {
                mutableState.handleReply(dialogue.current()) { history ->
                    val entries =
                        history.exchanges.flatMap { exchange ->
                            listOf(ChatEntry(exchange.user, isUser = true), ChatEntry(exchange.reply, isUser = false))
                        }
                    mutableState.update { it.copy(sessionId = history.sessionId, entries = entries) }
                    isHistoryLoaded = true
                }
            }
        }

        /** Wysyła niepustą wiadomość tekstową w kontekście [screenBuilding], jeżeli jest znany. */
        fun sendText(rawText: String, screenBuilding: String? = null) {
            val text = rawText.trim()
            if (text.isEmpty()) return
            runOperation(VoicePhase.THINKING) {
                val reply =
                    dialogue.sendText(
                        text = text,
                        sessionId = activeSessionId,
                        screenBuilding = screenBuilding,
                        wantAudio = mutableState.value.isAudioWanted,
                    )
                mutableState.handleReply(reply) { applyTurn(it) }
            }
        }

        /** Nagrywa wypowiedź i wysyła ją z opcjonalnym kontekstem [screenBuilding]. */
        fun recordTurn(screenBuilding: String? = null) {
            if (mutableState.value.phase == VoicePhase.SPEAKING) {
                recordAfterSpeech = { recordTurn(screenBuilding) }
                return
            }
            runOperation(VoicePhase.LISTENING) {
                val samples = recorder.record()
                if (samples.isEmpty()) {
                    mutableState.showError(VoiceError.NO_SPEECH)
                } else {
                    mutableState.update { it.copy(phase = VoicePhase.THINKING) }
                    mutableState.handleReply(
                        dialogue.sendAudio(
                            samples = samples,
                            sessionId = activeSessionId,
                            screenBuilding = screenBuilding,
                            wantAudio = mutableState.value.isAudioWanted,
                        ),
                    ) { applyTurn(it) }
                }
            }
        }

        /** Przełącza odczyt głosowy odpowiedzi i zatrzymuje odczyt po jego wyłączeniu. */
        fun toggleAudio() {
            mutableState.update { it.copy(isAudioWanted = !it.isAudioWanted) }
            if (!mutableState.value.isAudioWanted) stopAudio()
        }

        /** Zatrzymuje bieżący odczyt głosowy. */
        fun stopAudio() {
            speechJob?.cancel()
            audio.interrupt()
        }

        /** Zgłasza odmowę dostępu do mikrofonu. */
        fun onMicDenied() {
            mutableState.showError(VoiceError.MIC_DENIED)
        }

        /** Usuwa rozmowę po potwierdzeniu resetu przez serwer. */
        fun resetConversation() {
            runOperation(VoicePhase.THINKING) {
                mutableState.handleReply(dialogue.reset()) {
                    mutableState.update { state -> VoiceUiState(isAudioWanted = state.isAudioWanted) }
                    isHistoryLoaded = true
                }
            }
        }

        /** Usuwa akcję wykonaną przez aplikację. */
        fun consumeAction() {
            mutableState.update { it.copy(pendingAction = null) }
        }

        private fun runOperation(phase: VoicePhase, operation: suspend () -> Unit) {
            if (mutableState.value.phase != VoicePhase.IDLE) return
            mutableState.update { it.copy(phase = phase, error = null) }
            viewModelScope.launch {
                try {
                    operation()
                } finally {
                    mutableState.update { it.copy(phase = VoicePhase.IDLE) }
                }
                val recording = recordAfterSpeech
                recordAfterSpeech = null
                recording?.invoke()
            }
        }

        private suspend fun applyTurn(turn: DialogueTurn) {
            val entries =
                buildList {
                    if (turn.transcript.isNotBlank()) add(ChatEntry(turn.transcript, isUser = true))
                    add(ChatEntry(turn.replyText, isUser = false, tone = turn.tone))
                }
            mutableState.update { state ->
                state.copy(
                    sessionId = turn.sessionId,
                    entries = state.entries + entries,
                    chips = turn.chips.ifEmpty { DEFAULT_VOICE_CHIPS },
                    activeTone = turn.tone,
                    pendingAction = turn.action.takeUnless { it is DialogueAction.StayInSheet },
                )
            }
            isHistoryLoaded = true
            if (mutableState.value.isAudioWanted) {
                mutableState.update { it.copy(phase = VoicePhase.SPEAKING) }
                coroutineScope {
                    val speech = launch { audio.speak(ttsText = turn.ttsText, audioBase64 = turn.audioBase64) }
                    speechJob = speech
                    speech.join()
                }
                speechJob = null
            }
        }
    }

private fun MutableStateFlow<VoiceUiState>.showError(error: VoiceError) {
    update { it.copy(error = error) }
}

private inline fun <T> MutableStateFlow<VoiceUiState>.handleReply(reply: ServerReply<T>, onSuccess: (T) -> Unit) {
    when (reply) {
        is ServerReply.Ok -> onSuccess(reply.value)
        ServerReply.Offline -> showError(VoiceError.OFFLINE)
        ServerReply.Missing -> showError(VoiceError.SERVICE_UNAVAILABLE)
        is ServerReply.Fault -> showError(voiceErrorForHttp(reply.code))
    }
}
