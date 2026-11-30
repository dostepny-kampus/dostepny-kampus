/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import io.github.dostepnykampus.core.network.di.NetworkModule
import io.github.dostepnykampus.core.network.inspection.InspectionProgressApi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Błąd serwera niesie `type` problemu i `Retry-After` bez zmian w kodzie poszczególnych API.
 *
 * Wymagania: BR-26, NFR-34
 */
class ServerProblemTest {
    @Test
    fun keepsProblemTypeAndRetryAfter() {
        val response =
            MockResponse()
                .setResponseCode(TOO_MANY)
                .setHeader(name = "Retry-After", value = "30")
                .setBody("""{"type":"urn:dostepny-kampus:limit","title":"Za dużo żądań"}""")
        val expected =
            ApiResult.ServerError(
                TOO_MANY,
                problemType = "urn:dostepny-kampus:limit",
                retryAfterSeconds = RETRY_SECONDS,
            )
        assertEquals(expected, revoke(response), "problem i czas ponowienia z odpowiedzi")
    }

    @Test
    fun skipsBlankProblemType() {
        val response = MockResponse().setResponseCode(FORBIDDEN).setBody("""{"type":"about:blank"}""")
        assertEquals(ApiResult.ServerError(FORBIDDEN), revoke(response), "about:blank to brak typu")
    }

    @Test
    fun ignoresBodyThatIsNotProblem() {
        val response = MockResponse().setResponseCode(FORBIDDEN).setBody("<html>")
        assertEquals(ApiResult.ServerError(FORBIDDEN), revoke(response), "treść spoza JSON")
    }

    private fun revoke(response: MockResponse): ApiResult<Unit> =
        MockWebServer().use { server ->
            server.enqueue(response)
            server.start()
            val api = InspectionProgressApi(OkHttpClient(), NetworkModule.json(), server.url("/").toString())
            runBlocking { api.revoke(MARKER) }
        }

    private companion object {
        const val TOO_MANY = 429
        const val RETRY_SECONDS = 30L
        const val FORBIDDEN = 403
        const val MARKER = "3c2b1a09-8f7e-4d6c-b5a4-918273645546"
    }
}
