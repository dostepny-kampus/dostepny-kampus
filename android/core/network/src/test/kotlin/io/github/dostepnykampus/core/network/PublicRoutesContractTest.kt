/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import io.github.dostepnykampus.core.network.auth.PUBLIC_SEGMENTS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import java.nio.file.Path

/**
 * Trasy bez tokenu zgodne z `api/openapi.yaml`: przechwytywacz nie dołącza tokenu dokładnie do tych pierwszych
 * członów ścieżek, których wszystkie operacje mają w kontrakcie `security: []`. Nowa operacja publiczna albo
 * operacja z logowaniem pod publicznym członem daje czerwony test.
 */
class PublicRoutesContractTest {
    private val spec = OpenApiSpec(Path.of(requireNotNull(System.getProperty("openapi.file"))))

    @Test
    fun matchesPublicRoutes() {
        val operations =
            spec
                .node("/paths")
                .properties()
                .asSequence()
                .flatMap { path ->
                    path.value
                        .properties()
                        .filter { it.key in METHODS }
                        .map { segmentOf(path.key) to isPublic(it.value.path("security")) }
                }.toList()
        val public =
            operations
                .groupBy({ it.first }, { it.second })
                .filterValues { flags -> flags.all { it } }
                .keys
        assertEquals(public, PUBLIC_SEGMENTS, "trasy bez tokenu różne od operacji z security: [] w kontrakcie")
    }

    private fun isPublic(security: JsonNode): Boolean = security.isArray && security.size() == 0

    private fun segmentOf(path: String): String = path.trimStart('/').substringBefore('/').substringBefore('.')

    private companion object {
        val METHODS = setOf("get", "post", "put", "delete", "patch")
    }
}
