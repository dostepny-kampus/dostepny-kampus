/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Tekst treści żądania HTTP z [value] zapisanego przez [strategy].
 *
 * Wymagania: NFR-46
 *
 * @param T typ modelu kontraktu
 * @param strategy serializator modelu
 * @param value model do wysłania
 */
internal fun <T> Json.encodeContract(strategy: SerializationStrategy<T>, value: T): String =
    encodeToString(strategy, value)

/**
 * Model odczytany przez [strategy] z tekstu odpowiedzi HTTP [body].
 *
 * Wymagania: NFR-46
 *
 * @param T typ modelu kontraktu
 * @param strategy deserializator modelu
 * @param body tekst odpowiedzi
 * @throws IllegalArgumentException gdy [body] nie jest poprawnym JSON albo nie pasuje do modelu;
 *   [kotlinx.serialization.SerializationException] jest jej podtypem
 */
internal fun <T> Json.decodeContract(strategy: DeserializationStrategy<T>, body: String): T =
    decodeFromString(strategy, body)

/**
 * `type` problemu z treści odpowiedzi błędu.
 *
 * @param body treść odpowiedzi
 * @return `type`; `null`, gdy treść nie jest problemem, nie ma typu albo to `about:blank`
 */
internal fun problemTypeOf(body: String): String? =
    try {
        Json
            .parseToJsonElement(body)
            .jsonObject["type"]
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it != "about:blank" }
    } catch (_: IllegalArgumentException) {
        null
    }
