/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import io.github.dostepnykampus.core.network.ApiResult
import io.github.dostepnykampus.feature.voice.SpeechResult
import io.github.dostepnykampus.feature.voice.SpeechToText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * [SpeechToText] nad serwerem: nagranie idzie na `POST /speech/transcriptions` z tokenem konta. Odpowiedź 413 i 503,
 * brak sieci i każdy inny błąd to [SpeechResult.Unavailable]; pusty bufor to [SpeechResult.NoSpeech] bez wysyłki.
 * Kodowanie i wysyłka idą poza wątkiem wywołującego, a anulowanie korutyny przerywa żądanie.
 *
 * TODO(#1536): wiązanie w grafie Hilt modułu głosu.
 *
 * Wymagania: US4, NFR-57
 *
 * @param workContext kontekst kodowania i wysyłki
 * @param transcribe wysyła próbki i zwraca tekst albo `null`, gdy brak mowy
 */
internal class SpeechApiToText(
    private val workContext: CoroutineContext = Dispatchers.Default,
    private val transcribe: suspend (ShortArray) -> ApiResult<String?>,
) : SpeechToText {
    override suspend fun recognize(samples: ShortArray): SpeechResult {
        if (samples.isEmpty()) return SpeechResult.NoSpeech
        return withContext(workContext) { transcribe(samples).toSpeechResult() }
    }

    private fun ApiResult<String?>.toSpeechResult(): SpeechResult =
        when (this) {
            is ApiResult.Success -> value?.let(SpeechResult::Recognized) ?: SpeechResult.NoSpeech
            is ApiResult.NetworkError, is ApiResult.ServerError, ApiResult.NotFound -> SpeechResult.Unavailable
        }
}
