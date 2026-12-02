/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.io.File

/** Nagranie wypowiedzi w pamięci na fałszywym źródle PCM (emulator w CI nie ma dźwięku). */
class InMemoryRecordingTest {
    /** Źródło oddające kolejne kawałki [chunks]; po ostatnim zwraca -1 albo rzuca [failure]. */
    private class FakePcmSource(vararg chunks: ShortArray, private val failure: Exception? = null) : PcmSource {
        private val remaining = ArrayDeque(chunks.toList())
        var isRecording = false
            private set
        var reads = 0
            private set

        override fun start() {
            isRecording = true
        }

        override fun read(buffer: ShortArray): Int {
            reads++
            val chunk = remaining.removeFirstOrNull() ?: failure?.let { throw it } ?: return -1
            chunk.copyInto(buffer)
            return chunk.size
        }

        override fun stop() {
            isRecording = false
        }
    }

    @Test
    fun joinsChunksInMemory() {
        val source = FakePcmSource(shortArrayOf(1, 2), shortArrayOf(3), shortArrayOf())
        val samples = InMemoryRecording(source, chunkSamples = 4).record()

        assertArrayEquals(shortArrayOf(1, 2, 3), samples, "Próbki kolejnych kawałków w jednym nagraniu")
        assertFalse(source.isRecording, "Mikrofon zwolniony po nagraniu")
    }

    @Test
    fun stopsAtLengthLimit() {
        val source = FakePcmSource(shortArrayOf(1, 2, 3), shortArrayOf(4, 5, 6), shortArrayOf(7, 8, 9))

        val samples = InMemoryRecording(source, maxSamples = 5, chunkSamples = 3).record()

        assertArrayEquals(shortArrayOf(1, 2, 3, 4, 5), samples, "Nagranie kończy się na limicie długości")
        assertEquals(2, source.reads, "Po limicie źródło nie jest czytane")
    }

    @Test
    fun stopEndsRecording() {
        lateinit var recording: InMemoryRecording
        val source =
            object : PcmSource by FakePcmSource() {
                override fun read(buffer: ShortArray): Int {
                    recording.stop()
                    buffer[0] = 7
                    return 1
                }
            }
        recording = InMemoryRecording(source, chunkSamples = 1)

        assertArrayEquals(shortArrayOf(7), recording.record(), "Zatrzymanie kończy nagranie po bieżącym kawałku")
    }

    @Test
    fun sourceErrorReleasesMicrophone() {
        val source = FakePcmSource(shortArrayOf(1), failure = IllegalStateException("mikrofon zajęty"))

        assertThrows(
            IllegalStateException::class.java,
            { InMemoryRecording(source, chunkSamples = 1).record() },
            "Błąd źródła przerywa nagranie",
        )
        assertFalse(source.isRecording, "Mikrofon zwolniony także po błędzie źródła")
    }

    @Test
    fun noFileIsCreated() {
        val places =
            listOf(
                File(System.getProperty("java.io.tmpdir").orEmpty()),
                File(System.getProperty("user.dir").orEmpty()),
            )
        val before = places.map { it.list().orEmpty().toSet() }

        InMemoryRecording(FakePcmSource(ShortArray(1_600) { it.toShort() }), chunkSamples = 1_600).record()

        assertEquals(before, places.map { it.list().orEmpty().toSet() }, "Nagranie nie tworzy pliku")
    }
}
