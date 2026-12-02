/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.dialogue.DialogueAction
import io.github.dostepnykampus.core.model.dialogue.DialogueTone

/** Faza aktywności cienkiego klienta asystenta głosowego i tekstowego. */
enum class VoicePhase {
    /** Oczekuje na wpisanie wiadomości albo naciśnięcie mikrofonu. */
    IDLE,

    /** Trwa nagrywanie wypowiedzi mikrofonem w pamięci. */
    LISTENING,

    /** Trwa przetwarzanie tury przez serwer. */
    THINKING,

    /** Trwa odtwarzanie odpowiedzi głosowej (WAV z serwera albo TTS). */
    SPEAKING,
}

/**
 * Błąd komunikacji lub nagrywania prezentowany w arkuszu rozmowy.
 *
 * Wymagania: US4.2, NFR-57
 */
enum class VoiceError {
    /** Brak połączenia z serwerem. */
    OFFLINE,

    /** Nagranie przekroczyło limit 60 s lub 2 MB (HTTP 413). */
    RECORDING_TOO_LONG,

    /** Przekroczono limit żądań na minutę (HTTP 429). */
    RATE_LIMITED,

    /** Usługa mowy lub dialogu chwilowo niedostępna (HTTP 503). */
    SERVICE_UNAVAILABLE,

    /** W nagraniu nie wykryto mowy powyżej progu ciszy. */
    NO_SPEECH,

    /** Brak zgody na mikrofon — tryb tekstowy działa dalej. */
    MIC_DENIED,
}

/**
 * Pojedynczy dymek rozmowy w arkuszu asystenta.
 *
 * @property text treść wypowiedzi wyświetlana na ekranie
 * @property isUser czy to wypowiedź użytkownika
 * @property tone ton odpowiedzi asystenta
 */
data class ChatEntry(val text: String, val isUser: Boolean, val tone: DialogueTone = DialogueTone.NEUTRAL)

/**
 * Stan ekranu cienkiego klienta asystenta głosowego i tekstowego.
 *
 * Wymagania: US4.2, US4.3, US19.1
 *
 * @property sessionId identyfikator aktywnej sesji serwera
 * @property phase aktualna faza nagrywania, przetwarzania albo odczytu
 * @property entries historia dymków bieżącej rozmowy
 * @property chips podpowiedzi szybkiego wyboru zwrócone przez serwer
 * @property isAudioWanted czy serwer ma dołączać syntezę audio WAV
 * @property activeTone dobrany ton ostatniej odpowiedzi
 * @property error opcjonalny błąd wyświetlany w banerze
 * @property pendingAction opcjonalna akcja nawigacji do wykonania przez aplikację
 */
data class VoiceUiState(
    val sessionId: String = "",
    val phase: VoicePhase = VoicePhase.IDLE,
    val entries: List<ChatEntry> = emptyList(),
    val chips: List<String> = DEFAULT_VOICE_CHIPS,
    val isAudioWanted: Boolean = true,
    val activeTone: DialogueTone = DialogueTone.NEUTRAL,
    val error: VoiceError? = null,
    val pendingAction: DialogueAction? = null,
)

/** Domyślne podpowiedzi wyświetlane przed pierwszą turą rozmowy. */
val DEFAULT_VOICE_CHIPS: List<String> = listOf("Gdzie jest sala 329 w C-1?", "Wejście do A-1", "Zgłoś barierę", "Pomoc")

/** Mapuje kod błędu HTTP z serwera dialogu na komunikat stanu [VoiceError]. */
fun voiceErrorForHttp(code: Int): VoiceError =
    when (code) {
        HTTP_PAYLOAD_TOO_LARGE -> VoiceError.RECORDING_TOO_LONG
        HTTP_TOO_MANY_REQUESTS -> VoiceError.RATE_LIMITED
        else -> VoiceError.SERVICE_UNAVAILABLE
    }

private const val HTTP_PAYLOAD_TOO_LARGE = 413
private const val HTTP_TOO_MANY_REQUESTS = 429
