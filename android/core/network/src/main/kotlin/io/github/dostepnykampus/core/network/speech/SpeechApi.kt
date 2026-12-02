/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network.speech

import io.github.dostepnykampus.core.network.ApiResult
import io.github.dostepnykampus.core.network.decodeContract
import io.github.dostepnykampus.core.network.decodedResult
import io.github.dostepnykampus.core.network.exchange
import io.github.dostepnykampus.core.network.json.SpeechTranscription
import io.github.dostepnykampus.core.network.unexpectedResult
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.HttpURLConnection.HTTP_OK
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

/**
 * Klient HTTP rozpoznawania mowy: `POST /speech/transcriptions` z nagraniem WAV (PCM 16 bitów, 16 kHz, mono).
 *
 * Wynik to [ApiResult] z tekstem albo `null`, gdy w nagraniu nie ma mowy. Błąd sieci, kod 413 lub 503 i zła
 * treść nie wychodzą jako wyjątek. Żądanie ma własny limit czasu dłuższy niż u pozostałych klientów; token konta
 * dokłada klient z [http]. Anulowanie korutyny przerywa żądanie HTTP.
 *
 * Wymagania: US4, NFR-57
 *
 * @param http klient OkHttp
 * @param json parser JSON kontraktu
 * @param baseUrl adres serwera
 */
public class SpeechApi(http: OkHttpClient, private val json: Json, baseUrl: String) {
    private val base = baseUrl.toHttpUrl()
    private val speechHttp = http.newBuilder().callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()

    /**
     * Rozpoznaje [samples] w formacie PCM 16 bitów, 16 kHz, mono i zwraca tekst albo `null`, gdy brak mowy.
     *
     * @param samples próbki nagrania
     */
    public suspend fun transcribe(samples: ShortArray): ApiResult<String?> {
        val url =
            base
                .newBuilder()
                .addPathSegment("speech")
                .addPathSegment("transcriptions")
                .build()
        val request =
            Request
                .Builder()
                .url(url)
                .header(name = "Accept", value = "application/json, application/problem+json")
                .post(encodeWav(samples).toRequestBody(WAV))
                .build()
        return speechHttp.exchange(request) { code, body ->
            if (code == HTTP_OK) decodedResult(code) { text(body) } else unexpectedResult(code)
        }
    }

    private fun text(body: String): String? {
        val transcription = json.decodeContract(SpeechTranscription.serializer(), body)
        return if (transcription.speechDetected) requireNotNull(transcription.text) else null
    }

    private companion object {
        val WAV: MediaType = "audio/wav".toMediaType()
        const val CALL_TIMEOUT_SECONDS = 30L
    }
}

/** Pakuje próbki PCM 16 bitów, 16 kHz, mono do kontenera WAV. */
internal fun encodeWav(samples: ShortArray): ByteArray {
    val dataBytes = samples.size * WAV_BYTES_PER_SAMPLE
    val buffer = ByteBuffer.allocate(WAV_HEADER_BYTES + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
    buffer.put("RIFF".toByteArray())
    buffer.putInt(WAV_HEADER_BYTES - WAV_RIFF_PREFIX_BYTES + dataBytes)
    buffer.put("WAVEfmt ".toByteArray())
    buffer.putInt(WAV_FMT_CHUNK_BYTES)
    buffer.putShort(WAV_PCM_FORMAT)
    buffer.putShort(WAV_MONO)
    buffer.putInt(WAV_SAMPLE_RATE_HZ)
    buffer.putInt(WAV_SAMPLE_RATE_HZ * WAV_BYTES_PER_SAMPLE)
    buffer.putShort(WAV_BYTES_PER_SAMPLE.toShort())
    buffer.putShort(WAV_BITS_PER_SAMPLE)
    buffer.put("data".toByteArray())
    buffer.putInt(dataBytes)
    buffer.asShortBuffer().put(samples)
    return buffer.array()
}

private const val WAV_HEADER_BYTES = 44
private const val WAV_RIFF_PREFIX_BYTES = 8
private const val WAV_FMT_CHUNK_BYTES = 16
private const val WAV_PCM_FORMAT: Short = 1
private const val WAV_MONO: Short = 1
private const val WAV_BITS_PER_SAMPLE: Short = 16
private const val WAV_BYTES_PER_SAMPLE = 2
private const val WAV_SAMPLE_RATE_HZ = 16_000
