/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import android.Manifest
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import io.github.dostepnykampus.feature.voice.PcmSource
import io.github.dostepnykampus.feature.voice.SPEECH_SAMPLE_RATE

/**
 * [PcmSource] nad [AudioRecord]: źródło do rozpoznawania mowy, 16 kHz, mono, 16 bitów. Próbki trafiają tylko
 * do bufora w pamięci wywołującego. [start] wymaga uprawnienia `RECORD_AUDIO` z prośby dialogu.
 *
 * TODO(#1536): wiązanie w grafie Hilt modułu głosu.
 */
internal class AudioRecordPcmSource : PcmSource {
    private var record: AudioRecord? = null

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    override fun start() {
        val minBuffer = AudioRecord.getMinBufferSize(SPEECH_SAMPLE_RATE, CHANNEL, ENCODING)
        record =
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, SPEECH_SAMPLE_RATE, CHANNEL, ENCODING, minBuffer)
                .also { it.startRecording() }
    }

    override fun read(buffer: ShortArray): Int = record?.read(buffer, 0, buffer.size) ?: NOT_RECORDING

    override fun stop() {
        record?.run {
            stop()
            release()
        }
        record = null
    }

    private companion object {
        const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        const val NOT_RECORDING = -1
    }
}
