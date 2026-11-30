/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Response

private const val PROBLEM_LIMIT = 16_384L
private const val RETRY_AFTER = "Retry-After"
private const val NO_TYPE = "about:blank"

/**
 * Wynik [read] z odpowiedzi, a przy błędzie serwera także z `type` problemu i nagłówkiem `Retry-After`.
 * Jedno miejsce odczytu, więc każde API dostaje je bez zmian w swoim kodzie.
 *
 * Wymagania: BR-26, NFR-34
 *
 * @param T typ odczytanych danych
 * @param read wynik z odpowiedzi HTTP
 * @return wynik [read]; [ApiResult.ServerError] z kodem tej odpowiedzi uzupełniony o problem i czas ponowienia
 */
internal fun <T> Response.readWithProblem(read: (Response) -> ApiResult<T>): ApiResult<T> {
    val problem = if (isSuccessful) null else peekBody(PROBLEM_LIMIT).string()
    val result = read(this)
    return if (result is ApiResult.ServerError && result.cause == null && result.code == code) {
        result.copy(
            problemType = problem?.let(::problemTypeOf),
            retryAfterSeconds = header(RETRY_AFTER)?.trim()?.toLongOrNull(),
        )
    } else {
        result
    }
}

private fun problemTypeOf(body: String): String? =
    try {
        Json
            .parseToJsonElement(body)
            .jsonObject["type"]
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it != NO_TYPE }
    } catch (_: IllegalArgumentException) {
        null
    }
