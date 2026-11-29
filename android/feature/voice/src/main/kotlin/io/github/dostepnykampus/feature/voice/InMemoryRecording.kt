/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

/** Częstotliwość próbkowania nagrania dla rozpoznawania mowy. */
const val SPEECH_SAMPLE_RATE: Int = 16_000

/** Źródło próbek PCM 16 bitów, 16 kHz, mono; adapter nad `AudioRecord` jest w `app`. */
interface PcmSource {
    /** Zaczyna nagrywanie. */
    fun start()

    /** Wpisuje kolejne próbki do [buffer] i zwraca ich liczbę; wartość ujemna kończy nagranie (błąd źródła). */
    fun read(buffer: ShortArray): Int

    /** Kończy nagrywanie i zwalnia mikrofon. */
    fun stop()
}

/**
 * Nagranie jednej wypowiedzi tylko w pamięci, bez pliku na dysku, do wysłania przez [SpeechToText].
 * [record] blokuje wątek, więc wywołuje się je poza wątkiem interfejsu; kończy je [stop] albo limit długości.
 *
 * Wymagania: NFR-41
 *
 * TODO(#1454): limit długości nagrania z NFR.
 *
 * @param source źródło próbek z mikrofonu
 * @param maxSamples najwięcej próbek w nagraniu; domyślnie 30 s, okno Whispera
 * @param chunkSamples próbek czytanych naraz
 */
class InMemoryRecording(
    private val source: PcmSource,
    private val maxSamples: Int = DEFAULT_SECONDS * SPEECH_SAMPLE_RATE,
    private val chunkSamples: Int = SPEECH_SAMPLE_RATE / CHUNKS_PER_SECOND,
) {
    @Volatile
    private var isStopRequested = false

    /** Nagrywa do [stop], limitu albo błędu źródła i zwraca próbki; mikrofon jest zwalniany zawsze. */
    fun record(): ShortArray {
        isStopRequested = false
        val samples = ShortArray(maxSamples)
        val chunk = ShortArray(chunkSamples)
        var size = 0
        source.start()
        try {
            while (!isStopRequested && size < maxSamples) {
                val read = source.read(chunk)
                if (read < 0) break
                val copied = minOf(a = read, b = maxSamples - size)
                chunk.copyInto(destination = samples, destinationOffset = size, endIndex = copied)
                size += copied
            }
        } finally {
            source.stop()
        }
        return samples.copyOf(size)
    }

    /** Kończy [record] po bieżącym kawałku próbek. */
    fun stop() {
        isStopRequested = true
    }

    private companion object {
        const val DEFAULT_SECONDS = 30
        const val CHUNKS_PER_SECOND = 10
    }
}
