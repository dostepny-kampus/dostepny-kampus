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
import io.github.dostepnykampus.feature.voice.speech.VoiceRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Utrzymuje stan rozmowy, wysyła tekst lub nagranie i udostępnia akcję zwróconą przez serwer.
 *
 * Wymagania: US4.2, US4.3, US19.1, NFR-57
 */
@HiltViewModel
class VoiceViewModel
    @Inject
    constructor(
        private val dialogue: VoiceDialogue,
        private val recorder: VoiceRecorder,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(VoiceUiState())
        private var isHistoryLoaded = false

        /** Stan bieżącej rozmowy. */
        val uiState: StateFlow<VoiceUiState> = mutableState.asStateFlow()

        /** Odtwarza historię aktywnej rozmowy zalogowanego użytkownika. */
        fun loadCurrent() {
            if (isHistoryLoaded) return
            runOperation(VoicePhase.THINKING) {
                when (val reply = dialogue.current()) {
                    is ServerReply.Ok -> {
                        val entries =
                            reply.value.exchanges.flatMap { exchange ->
                                listOf(
                                    ChatEntry(exchange.user, isUser = true),
                                    ChatEntry(exchange.reply, isUser = false),
                                )
                            }
                        mutableState.update { it.copy(sessionId = reply.value.sessionId, entries = entries) }
                        isHistoryLoaded = true
                    }

                    ServerReply.Missing -> {
                        isHistoryLoaded = true
                    }

                    ServerReply.Offline -> {
                        showError(VoiceError.OFFLINE)
                    }

                    is ServerReply.Fault -> {
                        showError(voiceErrorForHttp(reply.code))
                    }
                }
            }
        }

        /** Wysyła niepustą wiadomość tekstową w kontekście [screenBuilding], jeżeli jest znany. */
        fun sendText(rawText: String, screenBuilding: String? = null) {
            val text = rawText.trim()
            if (text.isEmpty()) return
            runOperation(VoicePhase.THINKING) {
                val reply = dialogue.sendText(text = text, sessionId = activeSessionId(), screenBuilding = screenBuilding)
                handleReply(reply)
            }
        }

        /** Nagrywa wypowiedź i wysyła ją z opcjonalnym kontekstem [screenBuilding]. */
        fun recordTurn(screenBuilding: String? = null) {
            runOperation(VoicePhase.LISTENING) {
                val samples = recorder.record()
                if (samples.isEmpty()) {
                    showError(VoiceError.NO_SPEECH)
                } else {
                    mutableState.update { it.copy(phase = VoicePhase.THINKING) }
                    handleReply(
                        dialogue.sendAudio(
                            samples = samples,
                            sessionId = activeSessionId(),
                            screenBuilding = screenBuilding,
                            wantAudio = false,
                        ),
                    )
                }
            }
        }

        /** Zgłasza odmowę dostępu do mikrofonu. */
        fun onMicDenied() = showError(VoiceError.MIC_DENIED)

        /** Usuwa rozmowę po potwierdzeniu resetu przez serwer. */
        fun resetConversation() {
            runOperation(VoicePhase.THINKING) {
                when (val reply = dialogue.reset()) {
                    is ServerReply.Ok, ServerReply.Missing -> {
                        mutableState.update { VoiceUiState(isAudioWanted = it.isAudioWanted) }
                        isHistoryLoaded = true
                    }

                    ServerReply.Offline -> {
                        showError(VoiceError.OFFLINE)
                    }

                    is ServerReply.Fault -> {
                        showError(voiceErrorForHttp(reply.code))
                    }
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
            }
        }

        private fun activeSessionId(): String? = mutableState.value.sessionId.ifBlank { null }

        private fun handleReply(reply: ServerReply<DialogueTurn>) {
            when (reply) {
                is ServerReply.Ok -> {
                    val turn = reply.value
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
                }

                ServerReply.Offline -> {
                    showError(VoiceError.OFFLINE)
                }

                ServerReply.Missing -> {
                    showError(VoiceError.SERVICE_UNAVAILABLE)
                }

                is ServerReply.Fault -> {
                    showError(voiceErrorForHttp(reply.code))
                }
            }
        }

        private fun showError(error: VoiceError) {
            mutableState.update { it.copy(error = error) }
        }
    }
