/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.dialogue.DialogueTone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Testy stanu ekranu [VoiceUiState] oraz mapowania kodów HTTP na [VoiceError].
 *
 * Wymagania: US4.2, NFR-57
 */
class VoiceUiStateTest {
    @Test
    fun defaultsVoiceUiState() {
        val state = VoiceUiState()
        assertEquals(VoicePhase.IDLE, state.phase, "domyślna faza spoczynku")
        assertEquals(DEFAULT_VOICE_CHIPS, state.chips, "domyślne podpowiedzi startowe")
        assertTrue(state.isAudioWanted, "domyślnie włączony odczyt odpowiedzi")
        assertEquals(DialogueTone.NEUTRAL, state.activeTone, "domyślny neutralny ton")
        assertNull(state.error, "brak błędu na starcie")
        assertNull(state.pendingAction, "brak akcji na starcie")
    }

    @Test
    fun mapsHttpErrorCodes() {
        assertEquals(VoiceError.RECORDING_TOO_LONG, voiceErrorForHttp(413), "413 to za długie nagranie")
        assertEquals(VoiceError.RATE_LIMITED, voiceErrorForHttp(429), "429 to przekroczony limit")
        assertEquals(VoiceError.SERVICE_UNAVAILABLE, voiceErrorForHttp(503), "503 to niedostępna usługa")
        assertEquals(VoiceError.SERVICE_UNAVAILABLE, voiceErrorForHttp(500), "500 to niedostępna usługa")
    }
}
