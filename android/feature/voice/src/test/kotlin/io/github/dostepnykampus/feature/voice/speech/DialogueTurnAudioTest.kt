/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Base64

/**
 * Testy współpracy z TalkBack, pierwszeństwa WAV z serwera i kolejności mówienie → słuchanie.
 *
 * Wymagania: US4.2, NFR-19
 */
class DialogueTurnAudioTest {
    @Test
    fun skipsSpeechWhenTalkBackOn() =
        runTest {
            val events = mutableListOf<String>()
            val audio = audioFor(isTalkBack = true, hasWav = true, hasTts = true, log = events)
            val outcome = audio.speak(ttsText = "Sala 329", audioBase64 = WAV_B64)
            assertEquals(SpeakOutcome.DEFERRED_TO_TALKBACK, outcome, "TalkBack blokuje mowę")
            assertEquals(emptyList<String>(), events, "przy TalkBack brak odtwarzania WAV i TTS")
        }

    @Test
    fun prefersServerWavOverTts() =
        runTest {
            val events = mutableListOf<String>()
            val audio = audioFor(isTalkBack = false, hasWav = true, hasTts = true, log = events)
            val outcome = audio.speak(ttsText = "Sala 329", audioBase64 = WAV_B64)
            assertEquals(SpeakOutcome.PLAYED_SERVER_AUDIO, outcome, "WAV z serwera pierwszy")
            assertEquals(listOf("wav:play"), events, "TTS nie rusza po udanym WAV")
        }

    @Test
    fun fallsBackToTtsWithoutAudio() =
        runTest {
            val events = mutableListOf<String>()
            val audio = audioFor(isTalkBack = false, hasWav = false, hasTts = true, log = events)
            assertEquals(SpeakOutcome.SPOKEN_BY_TTS, audio.speak("Wejście główne"), "brak WAV przełącza na TTS")
            assertEquals(listOf("tts:play"), events, "lokalny TTS odczytuje tekst")
        }

    @Test
    fun recordsOnlyAfterSpeechEnds() =
        runTest {
            val events = mutableListOf<String>()
            val audio = audioFor(isTalkBack = false, hasWav = false, hasTts = true, log = events)
            val samples = audio.speakThenListen("Powiedz budynek")
            assertEquals(listOf("tts:play", "record"), events, "mikrofon startuje dopiero po końcu TTS")
            assertEquals(2, samples.size, "zwrócone próbki nagrania")
        }

    @Test
    fun interruptStopsBothPlayers() {
        val events = mutableListOf<String>()
        audioFor(isTalkBack = false, hasWav = true, hasTts = true, log = events).interrupt()
        assertTrue(events.containsAll(listOf("wav:stop", "tts:stop")), "przerwanie zatrzymuje WAV i TTS")
    }

    private fun audioFor(isTalkBack: Boolean, hasWav: Boolean, hasTts: Boolean, log: MutableList<String>) =
        DialogueTurnAudio(
            reader = { isTalkBack },
            clipPlayer =
                object : AudioClipPlayer {
                    override suspend fun playWav(wavBytes: ByteArray): Boolean = hasWav.also { log += "wav:play" }

                    override fun stop() {
                        log += "wav:stop"
                    }
                },
            tts =
                object : SuspendingSpeechOutput {
                    override suspend fun speakAndAwait(text: String): Boolean = hasTts.also { log += "tts:play" }

                    override fun stop() {
                        log += "tts:stop"
                    }
                },
            recorder = { shortArrayOf(1, 2).also { log += "record" } },
        )

    private companion object {
        val WAV_B64: String = Base64.getEncoder().encodeToString("RIFFtest".toByteArray())
    }
}
