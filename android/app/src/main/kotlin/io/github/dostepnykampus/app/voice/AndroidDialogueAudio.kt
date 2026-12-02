/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.accessibility.AccessibilityManager
import io.github.dostepnykampus.feature.voice.speech.AccessibilityReader
import io.github.dostepnykampus.feature.voice.speech.AudioClipPlayer
import io.github.dostepnykampus.feature.voice.speech.SuspendingSpeechOutput
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.resume

/** Adapter [AccessibilityReader] sprawdzający TalkBack w systemowym `AccessibilityManager`. */
internal class AndroidAccessibilityReader(context: Context) : AccessibilityReader {
    private val manager = context.applicationContext.getSystemService(AccessibilityManager::class.java)

    override fun isScreenReaderActive(): Boolean = manager?.isTouchExplorationEnabled == true
}

/** Odtwarzacz zsyntetyzowanych klipów WAV (PCM 16-bit mono) z odpowiedzi serwera nad [AudioTrack]. */
internal class AudioTrackWavPlayer(private val ioContext: CoroutineContext) : AudioClipPlayer {
    @Volatile
    private var activeTrack: AudioTrack? = null

    override suspend fun playWav(wavBytes: ByteArray): Boolean =
        withContext(ioContext) { if (wavBytes.size <= WAV_HEADER_BYTES) false else playPcm(wavBytes) }

    private fun playPcm(wavBytes: ByteArray): Boolean {
        val rate = ByteBuffer.wrap(wavBytes, SAMPLE_RATE_OFFSET, Int.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN).int
        val pcmLength = wavBytes.size - WAV_HEADER_BYTES
        val attrs =
            AudioAttributes
                .Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        val fmt =
            AudioFormat
                .Builder()
                .setSampleRate(rate.coerceIn(minimumValue = MIN_RATE, maximumValue = MAX_RATE))
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .build()
        val track = AudioTrack(attrs, fmt, pcmLength, AudioTrack.MODE_STATIC, 0)
        activeTrack = track
        return try {
            track.write(wavBytes, WAV_HEADER_BYTES, pcmLength)
            track.play()
            val frames = pcmLength / BYTES_PER_SAMPLE
            while (track.playState == AudioTrack.PLAYSTATE_PLAYING && track.playbackHeadPosition < frames) {
                Thread.sleep(POLL_MILLIS)
            }
            true
        } finally {
            activeTrack = null
            runCatching { track.stop() }
            track.release()
        }
    }

    override fun stop() {
        runCatching { activeTrack?.stop() }
    }

    private companion object {
        const val WAV_HEADER_BYTES = 44
        const val SAMPLE_RATE_OFFSET = 24
        const val BYTES_PER_SAMPLE = 2
        const val MIN_RATE = 8_000
        const val MAX_RATE = 48_000
        const val POLL_MILLIS = 20L
    }
}

/** Zawieszany adapter [SuspendingSpeechOutput] nad [TextToSpeech] z [UtteranceProgressListener]. */
internal class SuspendingTextToSpeech(context: Context) : SuspendingSpeechOutput {
    @Volatile
    private var isReady = false

    private val engine = TextToSpeech(context.applicationContext) { status -> isReady = status == TextToSpeech.SUCCESS }

    override suspend fun speakAndAwait(text: String): Boolean {
        if (!isReady || engine.setLanguage(POLISH) < TextToSpeech.LANG_AVAILABLE) return false
        val id = UUID.randomUUID().toString()
        return suspendCancellableCoroutine { continuation ->
            engine.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == id && continuation.isActive) continuation.resume(true)
                    }

                    @Deprecated("wymagane przez API Androida")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == id && continuation.isActive) continuation.resume(false)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId == id && continuation.isActive) continuation.resume(false)
                    }
                },
            )
            continuation.invokeOnCancellation { engine.stop() }
            val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
            if (result != TextToSpeech.SUCCESS && continuation.isActive) {
                continuation.resume(false)
            }
        }
    }

    override fun stop() {
        engine.stop()
    }

    private companion object {
        val POLISH: Locale = Locale.forLanguageTag("pl-PL")
    }
}
