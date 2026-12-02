/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.dostepnykampus.core.data.di.IoContext
import io.github.dostepnykampus.feature.voice.speech.AccessibilityReader
import io.github.dostepnykampus.feature.voice.speech.AudioClipPlayer
import io.github.dostepnykampus.feature.voice.speech.DialogueTurnAudio
import io.github.dostepnykampus.feature.voice.speech.PcmSource
import io.github.dostepnykampus.feature.voice.speech.SpeechActivityRecording
import io.github.dostepnykampus.feature.voice.speech.SpeechOutput
import io.github.dostepnykampus.feature.voice.speech.SuspendingSpeechOutput
import io.github.dostepnykampus.feature.voice.speech.VoiceRecorder
import kotlinx.coroutines.withContext
import javax.inject.Singleton
import kotlin.coroutines.CoroutineContext

/**
 * Wiązania modułu głosu w grafie Hilt: mikrofon, nagrywanie w pamięci oraz lokalny syntezator mowy.
 *
 * Wymagania: US4, NFR-41, NFR-57
 */
@Module
@InstallIn(SingletonComponent::class)
object VoiceModule {
    /** Źródło próbek PCM 16 kHz mono nad systemowym `AudioRecord`. */
    @Provides
    fun pcmSource(): PcmSource = AudioRecordPcmSource()

    /** Nagranie jednej wypowiedzi z wykrywaniem mowy i ciszy końcowej poza wątkiem interfejsu. */
    @Provides
    fun voiceRecorder(
        source: PcmSource,
        @IoContext ioContext: CoroutineContext,
    ): VoiceRecorder = VoiceRecorder { withContext(ioContext) { SpeechActivityRecording(source).record() } }

    /** Odpowiedzi dialogu mową nad systemowym `TextToSpeech` (tryb awaryjny bez audio z serwera). */
    @Provides
    @Singleton
    fun speechOutput(
        @ApplicationContext context: Context,
    ): SpeechOutput = TextToSpeechOutput(context)

    /** Wykrywanie czytnika ekranu TalkBack. */
    @Provides
    fun accessibilityReader(
        @ApplicationContext context: Context,
    ): AccessibilityReader = AndroidAccessibilityReader(context)

    /** Odtwarzacz zsyntetyzowanych klipów WAV z serwera. */
    @Provides
    fun audioClipPlayer(
        @IoContext ioContext: CoroutineContext,
    ): AudioClipPlayer = AudioTrackWavPlayer(ioContext)

    /** Zawieszany syntezator mowy czekający na koniec wypowiedzi przed startem mikrofonu. */
    @Provides
    @Singleton
    fun suspendingSpeechOutput(
        @ApplicationContext context: Context,
    ): SuspendingSpeechOutput = SuspendingTextToSpeech(context)

    /** Koordynator mowy, TalkBack i kolejności mówienie → słuchanie. */
    @Provides
    fun dialogueTurnAudio(
        reader: AccessibilityReader,
        clipPlayer: AudioClipPlayer,
        tts: SuspendingSpeechOutput,
        recorder: VoiceRecorder,
    ): DialogueTurnAudio = DialogueTurnAudio(reader = reader, clipPlayer = clipPlayer, tts = tts, recorder = recorder)
}
