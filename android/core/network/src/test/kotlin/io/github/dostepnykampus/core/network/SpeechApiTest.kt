/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import io.github.dostepnykampus.core.network.di.NetworkModule
import io.github.dostepnykampus.core.network.speech.SpeechApi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Rozpoznawanie mowy z nagrania (`POST /speech/transcriptions`) z atrapą serwera.
 *
 * Wymagania: US4, NFR-57
 */
class SpeechApiTest {
    @Test
    fun sendsWavAndReadsTranscription() {
        val (result, sent) = served(code = 200, body = TEXT_BODY, samples = shortArrayOf(1, -2, 3))
        assertEquals(ApiResult.Success("dzień dobry"), result, "rozpoznany tekst z odpowiedzi")
        assertEquals(listOf("POST", "/speech/transcriptions"), listOf(sent.method, sent.path), "metoda i ścieżka")
        assertEquals("audio/wav", sent.getHeader("Content-Type"), "typ treści żądania")
    }

    @Test
    fun sendsPcmInWavContainer() {
        val bytes = served(code = 200, body = TEXT_BODY, samples = shortArrayOf(1, -2, 3)).second.body.readByteArray()
        val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(WAV_HEADER_BYTES + 6, bytes.size, "rozmiar: nagłówek i trzy próbki po dwa bajty")
        assertEquals("RIFF", bytes.decodeToString(endIndex = 4), "nagłówek RIFF")
        assertEquals(16_000, header.getInt(24), "częstotliwość próbkowania 16 kHz")
        assertEquals(1, header.getShort(22).toInt(), "jeden kanał")
        assertEquals(listOf<Short>(1, -2, 3), List(3) { header.getShort(WAV_HEADER_BYTES + 2 * it) }, "próbki PCM")
    }

    @Test
    fun noSpeechIsNull() {
        val result = served(code = 200, body = NO_SPEECH_BODY, samples = shortArrayOf(0)).first
        assertEquals(ApiResult.Success(null), result, "nagranie bez mowy")
    }

    @Test
    fun payloadTooLargeIsServerError() {
        val result = served(code = 413, body = PROBLEM_BODY, samples = shortArrayOf(0)).first
        assertEquals(ApiResult.ServerError(413), result, "nagranie ponad limit")
    }

    @Test
    fun unavailableIsServerError() {
        val result = served(code = 503, body = PROBLEM_BODY, samples = shortArrayOf(0)).first
        assertEquals(ApiResult.ServerError(503), result, "usługa mowy niedostępna")
    }

    @Test
    fun speechWithoutTextIsServerError() {
        val result = served(code = 200, body = """{"speechDetected":true}""", samples = shortArrayOf(0)).first
        assertEquals(200, (result as? ApiResult.ServerError)?.code, "odpowiedź z mową bez tekstu")
    }

    @Test
    fun closedServerIsNetworkError() {
        val url =
            MockWebServer().use { server ->
                server.start()
                server.url("/").toString()
            }
        val api = SpeechApi(http = OkHttpClient(), json = NetworkModule.json(), baseUrl = url)
        val result = runBlocking { api.transcribe(shortArrayOf(0)) }
        assertTrue(result is ApiResult.NetworkError, "brak połączenia z serwerem")
    }

    private fun served(code: Int, body: String, samples: ShortArray): Pair<ApiResult<String?>, RecordedRequest> {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(code).setBody(body))
            server.start()
            val baseUrl = server.url("/").toString()
            val api = SpeechApi(http = OkHttpClient(), json = NetworkModule.json(), baseUrl = baseUrl)
            return runBlocking { api.transcribe(samples) } to server.takeRequest()
        }
    }

    private companion object {
        const val WAV_HEADER_BYTES = 44
        const val TEXT_BODY = """{"speechDetected":true,"text":"dzień dobry"}"""
        const val NO_SPEECH_BODY = """{"speechDetected":false}"""
        const val PROBLEM_BODY = """{"type":"about:blank"}"""
    }
}
