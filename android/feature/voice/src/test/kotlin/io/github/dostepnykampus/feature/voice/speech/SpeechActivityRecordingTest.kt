/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Testy wykrywania aktywności mowy i ciszy końcowej ([SpeechActivityRecording]).
 *
 * Wymagania: US4.2, NFR-57
 */
class SpeechActivityRecordingTest {
    private class ScriptedPcmSource(vararg chunks: ShortArray) : PcmSource {
        private val queue = ArrayDeque(chunks.toList())
        var isActive = false
            private set
        var reads = 0
            private set

        override fun start() {
            isActive = true
        }

        override fun read(buffer: ShortArray): Int {
            reads++
            val next = queue.removeFirstOrNull() ?: return -1
            next.copyInto(buffer)
            return next.size
        }

        override fun stop() {
            isActive = false
        }
    }

    @Test
    fun stopsAfterTrailingSilence() {
        val voice = ShortArray(4) { 2_000 }
        val quiet = ShortArray(4) { 10 }
        val source = ScriptedPcmSource(voice, quiet, quiet, voice)
        val config = VadConfig(speechThreshold = 500.0, trailingSilenceChunks = 2, maxSamples = 64, chunkSamples = 4)
        val levels = mutableListOf<Float>()

        val result = SpeechActivityRecording(source, config).record(onLevel = levels::add)

        assertEquals(12, result.size, "nagranie powinno skończyć się po dwóch cichych kawałkach")
        assertEquals(3, source.reads, "kolejne kawałki po ciszy nie są czytane")
        assertTrue(levels.first() > levels.last(), "poziom mowy wyższy niż poziom ciszy")
        assertFalse(source.isActive, "mikrofon zwolniony po zakończeniu")
    }

    @Test
    fun dropsPureSilenceRecording() {
        val quiet = ShortArray(4) { 5 }
        val source = ScriptedPcmSource(quiet, quiet, quiet, quiet)
        val config = VadConfig(speechThreshold = 500.0, initialSilenceChunks = 2, maxSamples = 64, chunkSamples = 4)

        val result = SpeechActivityRecording(source, config).record()

        assertEquals(0, result.size, "sama cisza zwraca pustą tablicę bez wysyłki")
        assertEquals(2, source.reads, "nagranie kończy się po limicie ciszy początkowej")
        assertFalse(source.isActive, "mikrofon zwolniony po odrzuceniu ciszy")
    }

    @Test
    fun keepsSpeechOnManualStop() {
        val voice = ShortArray(4) { 1_500 }
        lateinit var recorder: SpeechActivityRecording
        val source =
            object : PcmSource {
                override fun start() = Unit

                override fun read(buffer: ShortArray): Int {
                    voice.copyInto(buffer)
                    recorder.stop()
                    return voice.size
                }

                override fun stop() = Unit
            }
        val config = VadConfig(speechThreshold = 500.0, trailingSilenceChunks = 5, maxSamples = 64, chunkSamples = 4)
        recorder = SpeechActivityRecording(source, config)

        val result = recorder.record()

        assertEquals(4, result.size, "ręczne zatrzymanie zachowuje wykrytą mowę")
    }
}
