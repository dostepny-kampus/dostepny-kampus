/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import okhttp3.Response

private const val PROBLEM_LIMIT = 16_384L
private const val RETRY_AFTER = "Retry-After"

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
    val problem = if (isSuccessful) null else peekBody(PROBLEM_LIMIT).use { it.string() }
    val result = read(this)
    return if (result is ApiResult.ServerError && result.cause == null && result.code == code) {
        result.copy(
            problemType = problem?.let(::problemTypeOf),
            retryAfterSeconds = header(RETRY_AFTER)?.run { trim().toLongOrNull() },
        )
    } else {
        result
    }
}
