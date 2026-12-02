/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

import kotlin.math.sqrt

/**
 * Parametry progowego wykrywania aktywności mowy (RMS) dla nagrań PCM 16 bitów, 16 kHz, mono.
 *
 * Wymagania: US4.2, NFR-57
 *
 * @property speechThreshold minimalna wartość RMS uznawana za mowę
 * @property trailingSilenceChunks liczba kolejnych cichych kawałków kończących nagranie po mowie (domyślnie 1,5 s)
 * @property initialSilenceChunks limit ciszy przed początkiem mowy (domyślnie 5 s)
 * @property maxSamples twardy limit próbek w nagraniu (domyślnie 60 s = 960 000 próbek)
 * @property chunkSamples liczba próbek czytanych w jednym kroku (domyślnie 100 ms)
 */
data class VadConfig(
    val speechThreshold: Double = DEFAULT_SPEECH_THRESHOLD,
    val trailingSilenceChunks: Int = DEFAULT_TRAILING_SILENCE,
    val initialSilenceChunks: Int = DEFAULT_INITIAL_SILENCE,
    val maxSamples: Int = DEFAULT_MAX_SECONDS * SPEECH_SAMPLE_RATE,
    val chunkSamples: Int = SPEECH_SAMPLE_RATE / CHUNKS_PER_SECOND,
) {
    private companion object {
        const val DEFAULT_SPEECH_THRESHOLD = 450.0
        const val DEFAULT_TRAILING_SILENCE = 15
        const val DEFAULT_INITIAL_SILENCE = 50
        const val DEFAULT_MAX_SECONDS = 60
        const val CHUNKS_PER_SECOND = 10
    }
}

/**
 * Nagrywanie wypowiedzi w pamięci z wykrywaniem aktywności mowy (VAD oparte o RMS):
 * zatrzymuje się samoczynnie po ciszy końcowej, odrzuca nagrania bez wykrytej mowy
 * (zwraca pustą tablicę) i przekazuje znormalizowany poziom głośności do animacji.
 *
 * Wymagania: US4.2, NFR-41, NFR-57
 *
 * @param source źródło próbek PCM z mikrofonu
 * @param config progi i limity długości nagrania
 */
class SpeechActivityRecording(private val source: PcmSource, private val config: VadConfig = VadConfig()) {
    @Volatile
    private var isStopRequested = false

    /**
     * Nagrywa jedną wypowiedź do ciszy końcowej, ręcznego [stop] albo limitu długości;
     * zwraca pustą tablicę, gdy w nagraniu nie było mowy powyżej progu.
     *
     * @param onLevel wywołanie zwrotne ze znormalizowaną głośnością `0f..1f` bieżącego kawałka
     */
    fun record(onLevel: (Float) -> Unit = {}): ShortArray {
        isStopRequested = false
        val samples = ShortArray(config.maxSamples)
        val chunk = ShortArray(config.chunkSamples)
        var size = 0
        var hasSpeech = false
        var silentChunks = 0
        var isReading = true
        source.start()
        try {
            while (!isStopRequested && isReading && size < config.maxSamples) {
                val read = source.read(chunk)
                if (read < 0) {
                    isReading = false
                } else {
                    val copied = minOf(a = read, b = config.maxSamples - size)
                    chunk.copyInto(destination = samples, destinationOffset = size, endIndex = copied)
                    size += copied
                    val energy = chunkRms(chunk, copied)
                    onLevel(normalizedLevel(energy))
                    val isSpeech = energy >= config.speechThreshold
                    hasSpeech = hasSpeech || isSpeech
                    silentChunks = if (isSpeech) 0 else silentChunks + 1
                    isReading = !isSilenceLimitReached(hasSpeech, silentChunks)
                }
            }
        } finally {
            source.stop()
        }
        return if (hasSpeech) samples.copyOf(size) else ShortArray(0)
    }

    /** Zatrzymuje [record] po bieżącym kawałku próbek. */
    fun stop() {
        isStopRequested = true
    }

    private fun isSilenceLimitReached(hasSpeech: Boolean, silentChunks: Int): Boolean {
        val limit = if (hasSpeech) config.trailingSilenceChunks else config.initialSilenceChunks
        return silentChunks >= limit
    }

    private fun chunkRms(samples: ShortArray, count: Int): Double {
        if (count <= 0) return 0.0
        var sum = 0.0
        for (i in 0 until count) {
            val v = samples[i].toDouble()
            sum += v * v
        }
        return sqrt(sum / count)
    }

    private fun normalizedLevel(rms: Double): Float =
        (rms / LEVEL_CEILING).toFloat().coerceIn(minimumValue = 0f, maximumValue = 1f)

    private companion object {
        const val LEVEL_CEILING = 8_000.0
    }
}
