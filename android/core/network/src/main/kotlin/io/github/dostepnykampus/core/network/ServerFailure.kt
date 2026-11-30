/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import java.net.HttpURLConnection.HTTP_BAD_REQUEST
import java.net.HttpURLConnection.HTTP_CONFLICT
import java.net.HttpURLConnection.HTTP_ENTITY_TOO_LARGE
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_INTERNAL_ERROR
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED

private const val HTTP_TOO_MANY_REQUESTS = 429

/**
 * Co klient robi z odpowiedzią błędu serwera. Jedyne miejsce, które nadaje kodowi HTTP to znaczenie; kolejki
 * i ekrany pytają [fromCode] zamiast porównywać kody. Każdy kod 4xx z `api/openapi.yaml` ma tu jawną klasę, czego
 * pilnuje test kontraktu.
 *
 * TODO(#4580): kolejka zgłoszeń i zmian znaczników przechodzą na tę klasyfikację.
 *
 * Wymagania: BR-9, BR-26, NFR-34
 */
public enum class ServerFailure {
    /** Chwilowa niedostępność serwera: 5xx i limit żądań 429. Ta sama operacja przejdzie później. */
    TRY_LATER,

    /** Logowanie wygasło albo jest wymagane (401). Operacja przejdzie po nowym tokenie. */
    SIGN_IN,

    /** Serwer odmówił tej operacji. Ponowienie bez zmiany treści albo uprawnień skończy się tak samo. */
    REFUSED,
    ;

    /** Klasyfikacja kodów odpowiedzi. */
    public companion object {
        /** Kody 4xx z jawną klasą; kod spoza listy i spoza 5xx jest odmową. */
        internal val CLASSIFIED: Map<Int, ServerFailure> =
            mapOf(
                HTTP_BAD_REQUEST to REFUSED,
                HTTP_UNAUTHORIZED to SIGN_IN,
                HTTP_FORBIDDEN to REFUSED,
                HTTP_NOT_FOUND to REFUSED,
                HTTP_CONFLICT to REFUSED,
                HTTP_ENTITY_TOO_LARGE to REFUSED,
                HTTP_TOO_MANY_REQUESTS to TRY_LATER,
            )

        /**
         * Klasa odpowiedzi błędu.
         *
         * @param code kod HTTP odpowiedzi innej niż sukces
         * @return [TRY_LATER] dla 5xx i 429, [SIGN_IN] dla 401, w pozostałych przypadkach [REFUSED]
         */
        public fun fromCode(code: Int): ServerFailure =
            if (code >= HTTP_INTERNAL_ERROR) TRY_LATER else CLASSIFIED[code] ?: REFUSED
    }
}

/** Klasa tego błędu według [ServerFailure.fromCode]. Wymagania: BR-9, BR-26, NFR-34 */
public val ApiResult.ServerError.failure: ServerFailure
    get() = ServerFailure.fromCode(code)
