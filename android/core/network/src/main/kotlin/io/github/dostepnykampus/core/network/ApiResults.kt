/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.net.HttpURLConnection.HTTP_NOT_FOUND

/**
 * Wynik odczytu treści odpowiedzi udanej: [decode] albo [ApiResult.ServerError] z kodem [code] i przyczyną,
 * gdy treść nie pasuje do kontraktu.
 *
 * @param T typ odczytanych danych
 * @param code kod HTTP odpowiedzi
 * @param decode odczyt treści; zła treść to [IllegalArgumentException]
 */
internal fun <T> decodedResult(code: Int, decode: () -> T): ApiResult<T> =
    try {
        ApiResult.Success(decode())
    } catch (error: IllegalArgumentException) {
        ApiResult.ServerError(code = code, cause = error)
    }

/** Wynik odpowiedzi z kodem [code], którego klient nie oczekuje: 404 to [ApiResult.NotFound], reszta błąd serwera. */
internal fun unexpectedResult(code: Int): ApiResult<Nothing> =
    if (code == HTTP_NOT_FOUND) ApiResult.NotFound else ApiResult.ServerError(code)

/**
 * To samo co [unexpectedResult], ale błąd serwera niesie pole `type` z treści `application/problem+json`, żeby
 * warstwa danych odróżniła odmowy o tym samym kodzie HTTP. Treść, która nie jest obiektem JSON, daje błąd bez typu.
 *
 * Wymagania: NFR-34
 *
 * @param code kod HTTP odpowiedzi
 * @param body treść odpowiedzi
 */
internal fun Json.problemResult(code: Int, body: String): ApiResult<Nothing> =
    if (code == HTTP_NOT_FOUND) {
        ApiResult.NotFound
    } else {
        ApiResult.ServerError(code = code, problemType = problemTypeOf(body))
    }

private fun Json.problemTypeOf(body: String): String? =
    try {
        val problem = decodeContract(JsonElement.serializer(), body) as? JsonObject
        (problem?.get("type") as? JsonPrimitive)?.contentOrNull
    } catch (_: IllegalArgumentException) {
        null
    }
