/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import io.github.dostepnykampus.feature.voice.speech.AccessibilityReader
import io.github.dostepnykampus.feature.voice.speech.AudioClipPlayer
import io.github.dostepnykampus.feature.voice.speech.DialogueTurnAudio
import io.github.dostepnykampus.feature.voice.speech.PcmSource
import io.github.dostepnykampus.feature.voice.speech.SpeechOutput
import io.github.dostepnykampus.feature.voice.speech.SuspendingSpeechOutput
import io.github.dostepnykampus.feature.voice.speech.VoiceRecorder

/** Atrapy modułu głosu w testach Hilt: bez prawdziwego mikrofonu i `TextToSpeech`. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [VoiceModule::class])
object TestVoiceModule {
    /** Puste źródło próbek PCM, które od razu kończy nagranie. */
    @Provides
    fun pcmSource(): PcmSource =
        object : PcmSource {
            override fun start() = Unit

            override fun read(buffer: ShortArray): Int = -1

            override fun stop() = Unit
        }

    /** Atrapa nagrywania zwracająca pusty bufor. */
    @Provides
    fun voiceRecorder(): VoiceRecorder = VoiceRecorder { ShortArray(0) }

    /** Atrapa mowy bez silnika `TextToSpeech`. */
    @Provides
    fun speechOutput(): SpeechOutput = SpeechOutput { false }

    /** Atrapa czytnika ekranu TalkBack. */
    @Provides
    fun accessibilityReader(): AccessibilityReader = AccessibilityReader { false }

    /** Atrapa odtwarzacza klipów WAV. */
    @Provides
    fun audioClipPlayer(): AudioClipPlayer =
        object : AudioClipPlayer {
            override suspend fun playWav(wavBytes: ByteArray): Boolean = false

            override fun stop() = Unit
        }

    /** Atrapa zawieszanego syntezatora mowy. */
    @Provides
    fun suspendingSpeechOutput(): SuspendingSpeechOutput =
        object : SuspendingSpeechOutput {
            override suspend fun speakAndAwait(text: String): Boolean = false

            override fun stop() = Unit
        }

    /** Koordynator audio na atrapach testowych. */
    @Provides
    fun dialogueTurnAudio(
        reader: AccessibilityReader,
        clipPlayer: AudioClipPlayer,
        tts: SuspendingSpeechOutput,
        recorder: VoiceRecorder,
    ): DialogueTurnAudio = DialogueTurnAudio(reader = reader, clipPlayer = clipPlayer, tts = tts, recorder = recorder)
}
