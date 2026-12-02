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
import io.github.dostepnykampus.feature.voice.speech.PcmSource
import io.github.dostepnykampus.feature.voice.speech.SpeechOutput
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
}
