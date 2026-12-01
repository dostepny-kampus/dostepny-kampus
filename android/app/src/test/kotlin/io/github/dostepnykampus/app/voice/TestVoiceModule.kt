/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import io.github.dostepnykampus.feature.voice.PcmSource
import io.github.dostepnykampus.feature.voice.SpeechOutput
import io.github.dostepnykampus.feature.voice.SpeechResult
import io.github.dostepnykampus.feature.voice.SpeechToText
import io.github.dostepnykampus.feature.voice.VoiceRecorder

/** Atrapy modułu głosu w testach Hilt: bez prawdziwego mikrofonu, serwera mowy i `TextToSpeech`. */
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

    /** Atrapa rozpoznawania mowy zwracająca brak mowy. */
    @Provides
    fun speechToText(): SpeechToText = SpeechToText { SpeechResult.NoSpeech }

    /** Atrapa mowy bez silnika `TextToSpeech`. */
    @Provides
    fun speechOutput(): SpeechOutput = SpeechOutput { false }
}
