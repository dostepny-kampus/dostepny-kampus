/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import android.speech.tts.TextToSpeech
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowTextToSpeech
import java.util.Locale

/** Odpowiedzi dialogu mową: z polskim głosem telefonu i bez niego. */
@RunWith(RobolectricTestRunner::class)
class TextToSpeechOutputTest {
    private lateinit var engine: TextToSpeech
    private lateinit var initListener: TextToSpeech.OnInitListener

    private val output =
        TextToSpeechOutput { listener ->
            initListener = listener
            TextToSpeech(RuntimeEnvironment.getApplication(), listener).also { engine = it }
        }

    @Test
    fun speaksWithPolishVoice() {
        ShadowTextToSpeech.addLanguageAvailability(Locale.forLanguageTag("pl-PL"))
        initListener.onInit(TextToSpeech.SUCCESS)

        assertTrue("Z polskim głosem odpowiedź jest wypowiedziana", output.speak("Jaka to bariera?"))
        assertEquals("Silnik dostał tekst odpowiedzi", "Jaka to bariera?", shadowOf(engine).lastSpokenText)
    }

    @Test
    fun textOnlyWithoutPolishVoice() {
        initListener.onInit(TextToSpeech.SUCCESS)

        assertFalse("Bez polskiego głosu zostaje tylko tekst", output.speak("Jaka to bariera?"))
        assertNull("Silnik nic nie mówi", shadowOf(engine).lastSpokenText)
    }

    @Test
    fun textOnlyUntilInitSucceeds() {
        ShadowTextToSpeech.addLanguageAvailability(Locale.forLanguageTag("pl-PL"))
        assertFalse("Przed inicjalizacją zostaje tylko tekst", output.speak("Mam zdjęcie."))

        initListener.onInit(TextToSpeech.ERROR)
        assertFalse("Po błędzie inicjalizacji zostaje tylko tekst", output.speak("Mam zdjęcie."))
        assertNull("Silnik nic nie mówi", shadowOf(engine).lastSpokenText)
    }

    @Test
    fun shutdownReleasesEngine() {
        output.shutdown()

        assertTrue("Silnik mowy zwolniony", shadowOf(engine).isShutdown)
    }
}
