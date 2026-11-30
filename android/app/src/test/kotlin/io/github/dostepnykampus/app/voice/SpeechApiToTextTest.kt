/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import io.github.dostepnykampus.core.network.ApiResult
import io.github.dostepnykampus.feature.voice.SpeechResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

/**
 * Odpowiedź serwera rozpoznawania mowy zamieniona na wynik dla dialogu głosowego.
 *
 * Wymagania: US4, NFR-57
 */
class SpeechApiToTextTest {
    @Test
    fun recognizedTextIsSentToDialog() {
        val result = recognize(ApiResult.Success("dzień dobry"))
        assertEquals("rozpoznany tekst", SpeechResult.Recognized("dzień dobry"), result)
    }

    @Test
    fun missingSpeechIsNoSpeech() {
        assertEquals("nagranie bez mowy", SpeechResult.NoSpeech, recognize(ApiResult.Success(null)))
    }

    @Test
    fun tooLargeRecordingIsUnavailable() {
        assertEquals("nagranie ponad limit", SpeechResult.Unavailable, recognize(ApiResult.ServerError(413)))
    }

    @Test
    fun serviceDownIsUnavailable() {
        assertEquals("usługa niedostępna", SpeechResult.Unavailable, recognize(ApiResult.ServerError(503)))
    }

    @Test
    fun missingNetworkIsUnavailable() {
        val result = ApiResult.NetworkError(IOException("brak sieci"))
        assertEquals("brak sieci", SpeechResult.Unavailable, recognize(result))
    }

    @Test
    fun emptyRecordingIsNoSpeech() {
        val sent = mutableListOf<ShortArray>()
        val adapter =
            SpeechApiToText { samples ->
                sent += samples
                ApiResult.Success(null)
            }
        val result = runBlocking { adapter.recognize(ShortArray(0)) }
        assertEquals("pusty bufor bez mowy", SpeechResult.NoSpeech, result)
        assertEquals("pusty bufor nie idzie do serwera", 0, sent.size)
    }

    @Test
    fun samplesAreSentUnchanged() {
        val sent = mutableListOf<ShortArray>()
        val adapter =
            SpeechApiToText { samples ->
                sent += samples
                ApiResult.Success("winda")
            }
        runBlocking { adapter.recognize(shortArrayOf(1, -2)) }
        assertEquals("próbki przekazane do serwera", listOf(1, -2), sent.single().toList().map { it.toInt() })
    }

    private fun recognize(response: ApiResult<String?>): SpeechResult =
        runBlocking { SpeechApiToText { response }.recognize(shortArrayOf(0)) }
}
