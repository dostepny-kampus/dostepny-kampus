/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

import java.util.Base64

/** Wykrywa aktywny czytnik ekranu (TalkBack), przy którym aplikacja nie nakłada własnej mowy. */
fun interface AccessibilityReader {
    /** Czy w systemie działa eksploracja dotykiem (TalkBack). */
    fun isScreenReaderActive(): Boolean
}

/** Odtwarza zsyntetyzowany przez serwer klip WAV bez blokowania wątku interfejsu. */
interface AudioClipPlayer {
    /** Odtwarza bajty [wavBytes] do końca i zwraca `true`, jeśli odtwarzanie się powiodło. */
    suspend fun playWav(wavBytes: ByteArray): Boolean

    /** Przerywa bieżące odtwarzanie klipu. */
    fun stop()
}

/** Zawieszany adapter lokalnego syntezatora mowy (`TextToSpeech`) czekający na koniec wypowiedzi. */
interface SuspendingSpeechOutput {
    /** Wypowiada [text] i kończy korutynę dopiero po zakończeniu mowy; zwraca `false` bez głosu. */
    suspend fun speakAndAwait(text: String): Boolean

    /** Przerywa bieżącą wypowiedź syntezatora. */
    fun stop()
}

/**
 * Wynik próby odczytu odpowiedzi asystenta.
 *
 * Wymagania: US4.2, NFR-19
 */
enum class SpeakOutcome {
    /** Aktywny TalkBack — odpowiedź ogłasza region aktywny bez własnej syntezy. */
    DEFERRED_TO_TALKBACK,

    /** Odtworzono nagranie WAV z Pipera z odpowiedzi serwera. */
    PLAYED_SERVER_AUDIO,

    /** Odczytano odpowiedź przez lokalny syntezator Android TTS (fallback). */
    SPOKEN_BY_TTS,

    /** Brak dostępnego audio — odpowiedź została tylko tekstem na ekranie. */
    TEXT_ONLY,
}

/**
 * Koordynuje kolejność mówienie → słuchanie oraz współpracę z TalkBack:
 * przy TalkBack nie używa syntezy, preferuje WAV z serwera nad lokalnym TTS,
 * a nagrywanie uruchamia dopiero po pełnym zakończeniu odtwarzania.
 *
 * Wymagania: US4.2, NFR-19, NFR-57
 */
class DialogueTurnAudio(
    private val reader: AccessibilityReader,
    private val clipPlayer: AudioClipPlayer,
    private val tts: SuspendingSpeechOutput,
    private val recorder: VoiceRecorder,
) {
    /** Odczytuje odpowiedź ([audioBase64] z serwera albo awaryjnie [ttsText] przez TTS), pomijając przy TalkBack. */
    suspend fun speak(ttsText: String, audioBase64: String = ""): SpeakOutcome =
        when {
            reader.isScreenReaderActive() -> SpeakOutcome.DEFERRED_TO_TALKBACK
            playServerAudio(audioBase64) -> SpeakOutcome.PLAYED_SERVER_AUDIO
            ttsText.isNotBlank() && tts.speakAndAwait(ttsText) -> SpeakOutcome.SPOKEN_BY_TTS
            else -> SpeakOutcome.TEXT_ONLY
        }

    private suspend fun playServerAudio(audioBase64: String): Boolean {
        val wav = decodeBase64OrNull(audioBase64)
        return wav != null && clipPlayer.playWav(wav)
    }

    /** Odczytuje odpowiedź do końca, a dopiero potem uruchamia nagrywanie mikrofonu. */
    suspend fun speakThenListen(ttsText: String, audioBase64: String = ""): ShortArray {
        speak(ttsText = ttsText, audioBase64 = audioBase64)
        return recorder.record()
    }

    /** Natychmiast przerywa odtwarzanie audio z serwera oraz lokalny syntezator mowy. */
    fun interrupt() {
        clipPlayer.stop()
        tts.stop()
    }

    private fun decodeBase64OrNull(raw: String): ByteArray? {
        if (raw.isBlank()) return null
        return runCatching { Base64.getDecoder().decode(raw) }.getOrNull()?.takeIf { it.isNotEmpty() }
    }
}
