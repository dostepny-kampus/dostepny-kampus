/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import io.github.dostepnykampus.feature.voice.SpeechOutput
import java.util.Locale

/**
 * [SpeechOutput] nad systemowym [TextToSpeech] z polskim głosem telefonu. Do zakończenia inicjalizacji,
 * po jej błędzie i bez polskiego głosu [speak] zwraca `false`, więc dialog pokazuje tylko tekst.
 *
 * TODO(#1536): wiązanie w grafie Hilt modułu głosu.
 *
 * @param createEngine tworzy silnik z podanym słuchaczem inicjalizacji
 */
internal class TextToSpeechOutput(
    createEngine: (TextToSpeech.OnInitListener) -> TextToSpeech,
) : SpeechOutput {
    @Volatile
    private var initialized = false

    private val engine = createEngine { status -> initialized = status == TextToSpeech.SUCCESS }

    /** Adapter z silnikiem systemu dla [context]. */
    constructor(context: Context) : this({ listener -> TextToSpeech(context.applicationContext, listener) })

    override fun speak(text: String): Boolean =
        initialized &&
            engine.setLanguage(POLISH) >= TextToSpeech.LANG_AVAILABLE &&
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID) == TextToSpeech.SUCCESS

    /** Zwalnia silnik mowy, gdy ekran dialogu znika. */
    fun shutdown() {
        engine.shutdown()
    }

    private companion object {
        val POLISH: Locale = Locale.forLanguageTag("pl-PL")
        const val UTTERANCE_ID = "odpowiedz-dialogu"
    }
}
