/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.dostepnykampus.core.network.speech.SpeechApi
import io.github.dostepnykampus.feature.voice.PcmSource
import io.github.dostepnykampus.feature.voice.SpeechOutput
import io.github.dostepnykampus.feature.voice.SpeechResult
import io.github.dostepnykampus.feature.voice.SpeechToText
import io.github.dostepnykampus.feature.voice.VoiceRecorder
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject
import kotlin.coroutines.EmptyCoroutineContext

/** Graf Hilt dostarcza zależności modułu głosu, a `VoiceModule` wiąże adaptery produkcyjne. Wymagania: US4 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class VoiceHiltTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var pcmSource: PcmSource

    @Inject
    lateinit var recorder: VoiceRecorder

    @Inject
    lateinit var speechToText: SpeechToText

    @Inject
    lateinit var speechOutput: SpeechOutput

    /** Wstrzykuje zależności z grafu Hilt przed każdym testem. */
    @Before
    fun setUp() {
        hilt.inject()
    }

    /** Graf Hilt buduje się i wstrzykuje wszystkie porty modułu głosu. */
    @Test
    fun injectsVoicePortsFromGraph() =
        runBlocking {
            val samples = recorder.record()
            assertEquals("puste nagranie z atrapy", 0, samples.size)
            assertEquals("brak mowy z atrapy", SpeechResult.NoSpeech, speechToText.recognize(samples))
            assertFalse("atrapa mowy bez silnika", speechOutput.speak("test"))
            assertEquals("puste źródło PCM kończy odczyt", -1, pcmSource.read(ShortArray(1)))
        }

    /** Produkcyjny `VoiceModule` zwraca adaptery nagrywania i rozpoznawania mowy. */
    @Test
    fun providesProductionBindings() =
        runBlocking {
            assertTrue("źródło PCM nad AudioRecord", VoiceModule.pcmSource() is AudioRecordPcmSource)
            val recorder = VoiceModule.voiceRecorder(source = pcmSource, ioContext = EmptyCoroutineContext)
            assertEquals("nagranie z pustego źródła", 0, recorder.record().size)
            val api = SpeechApi(http = OkHttpClient(), json = Json, baseUrl = "https://example.invalid")
            val stt = VoiceModule.speechToText(api = api, ioContext = EmptyCoroutineContext)
            assertEquals("puste próbki bez wysyłki", SpeechResult.NoSpeech, stt.recognize(ShortArray(0)))
        }
}
