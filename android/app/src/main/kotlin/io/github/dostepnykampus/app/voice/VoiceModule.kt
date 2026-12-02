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
import io.github.dostepnykampus.feature.voice.speech.InMemoryRecording
import io.github.dostepnykampus.feature.voice.speech.PcmSource
import io.github.dostepnykampus.feature.voice.speech.SpeechOutput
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

    /** Nagranie jednej wypowiedzi w pamięci poza wątkiem interfejsu. */
    @Provides
    fun voiceRecorder(
        source: PcmSource,
        @IoContext ioContext: CoroutineContext,
    ): VoiceRecorder = VoiceRecorder { withContext(ioContext) { InMemoryRecording(source).record() } }

    /** Odpowiedzi dialogu mową nad systemowym `TextToSpeech` (tryb awaryjny bez audio z serwera). */
    @Provides
    @Singleton
    fun speechOutput(
        @ApplicationContext context: Context,
    ): SpeechOutput = TextToSpeechOutput(context)
}
