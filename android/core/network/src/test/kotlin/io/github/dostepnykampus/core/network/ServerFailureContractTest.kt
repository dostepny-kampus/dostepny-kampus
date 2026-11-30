/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.nio.file.Path

/**
 * Klasyfikacja kodów błędów zgodna z `api/openapi.yaml`: każdy kod 4xx, który kontrakt deklaruje dla jakiejkolwiek
 * operacji, ma w [ServerFailure] jawną klasę. Nowy kod w kontrakcie bez decyzji w telefonie daje czerwony test.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ServerFailureContractTest {
    private val spec = OpenApiSpec(Path.of(requireNotNull(System.getProperty("openapi.file"))))

    @Test
    fun classifiesContractClientErrors() {
        val declared = declaredCodes().filter { it in CLIENT_ERRORS }.toSortedSet()
        assertTrue(declared.isNotEmpty(), "kontrakt deklaruje kody 4xx")
        assertEquals(
            emptyList<Int>(),
            declared.filterNot { it in ServerFailure.CLASSIFIED },
            "kod 4xx z kontraktu bez klasy w ServerFailure",
        )
    }

    @Test
    fun retriesThrottlingAndFaults() {
        val codes = listOf(TOO_MANY_REQUESTS, INTERNAL_ERROR, UNAVAILABLE)
        assertEquals(
            codes.map { ServerFailure.TRY_LATER },
            codes.map(ServerFailure::fromCode),
            "429 i 5xx przejdą później (BR-9)",
        )
    }

    @Test
    fun asksToSignInOnUnauthorized() {
        assertEquals(ServerFailure.SIGN_IN, ApiResult.ServerError(UNAUTHORIZED).failure, "401 wymaga logowania (BR-26)")
    }

    @Test
    fun refusesOtherClientErrors() {
        val codes = listOf(BAD_REQUEST, FORBIDDEN, NOT_FOUND, CONFLICT, TOO_LARGE, UNKNOWN_CLIENT_ERROR)
        assertEquals(
            codes.map { ServerFailure.REFUSED },
            codes.map(ServerFailure::fromCode),
            "odmowa nie ponawia się sama",
        )
    }

    private fun declaredCodes(): List<Int> =
        spec
            .node("/paths")
            .properties()
            .asSequence()
            .flatMap { path -> path.value.properties() }
            .flatMap { operation ->
                operation.value
                    .path("responses")
                    .properties()
                    .map { it.key }
            }.mapNotNull(String::toIntOrNull)
            .toList()

    private companion object {
        val CLIENT_ERRORS = 400..499
        const val BAD_REQUEST = 400
        const val UNAUTHORIZED = 401
        const val FORBIDDEN = 403
        const val NOT_FOUND = 404
        const val CONFLICT = 409
        const val TOO_LARGE = 413
        const val UNKNOWN_CLIENT_ERROR = 418
        const val TOO_MANY_REQUESTS = 429
        const val INTERNAL_ERROR = 500
        const val UNAVAILABLE = 503
    }
}
