/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

/**
 * Odpowiedzi dialogu mową. Adapter nad `TextToSpeech` jest w `app`; aplikacja nie pobiera głosu sama,
 * więc telefon bez polskiego głosu pokazuje odpowiedź tylko tekstem.
 */
fun interface SpeechOutput {
    /** Wypowiada [text]; `false`, gdy głosu nie ma i odpowiedź zostaje tylko na ekranie. */
    fun speak(text: String): Boolean
}
