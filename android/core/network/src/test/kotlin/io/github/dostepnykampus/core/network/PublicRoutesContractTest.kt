/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import io.github.dostepnykampus.core.network.auth.PUBLIC_SEGMENTS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

/**
 * Trasy bez tokenu w przechwytywaczu są tymi samymi operacjami, które kontrakt opisuje jako `security: []`.
 * Nowa operacja publiczna w `api/openapi.yaml` bez zmiany przechwytywacza albo odwrotnie zatrzymuje ten test.
 *
 * Wymagania: NFR-35
 */
class PublicRoutesContractTest {
    private val spec = OpenApiSpec(Path.of(requireNotNull(System.getProperty("openapi.file"))))

    private val operations: List<Operation> =
        spec
            .node("/paths")
            .properties()
            .flatMap { (path, item) ->
                item.properties().map { (method, operation) ->
                    val security = operation.path("security")
                    Operation(
                        name = "${method.uppercase()} $path",
                        segment = path.removePrefix("/").substringBefore("/"),
                        isOpen = operation.has("security") && security.isEmpty,
                    )
                }
            }

    @Test
    fun publicSegmentsFollowContract() {
        val open = operations.filter { it.isOpen }.map { it.segment }.toSet()
        assertEquals(open, PUBLIC_SEGMENTS, "trasy bez tokenu w przechwytywaczu = operacje security: [] z kontraktu")
    }

    @Test
    fun publicSegmentsHaveNoClosedOperation() {
        val closed = operations.filter { it.segment in PUBLIC_SEGMENTS && !it.isOpen }.map { it.name }
        assertEquals(emptyList<String>(), closed, "trasa bez tokenu nie obejmuje operacji z logowaniem")
    }

    private data class Operation(val name: String, val segment: String, val isOpen: Boolean)
}
