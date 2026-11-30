/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.room

import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.RoomList
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Import kolejki budynków szczegółowych z katalogu. Wymagania: BR-G3, NFR-48 */
class FloorPlanImportTest {
    @Test
    fun importsDetailedBuildings() =
        runBlocking {
            val plans = ImportLog()
            val initial = BuildingCatalog(buildings = emptyList(), entrances = emptyList(), attribution = "")
            assertNull(importCatalogPlans(catalog = initial, plans = plans), "Brak listy oznacza ponowienie próby")
            val ready = initial.copy(detailed = setOf("C-13", "B-1"), hasServerList = true)
            val report = importCatalogPlans(catalog = ready, plans = plans)
            assertEquals(listOf(listOf("B-1", "C-13")), plans.requests, "Import obejmuje tylko budynki szczegółowe")
            assertEquals(FloorPlanImportReport(listOf("B-1")), report, "Raport wskazuje nieudane pobrania")
        }

    private class ImportLog : FloorPlans {
        val requests = mutableListOf<List<String>>()

        override suspend fun importAll(symbols: List<String>): FloorPlanImportReport {
            requests += symbols
            return FloorPlanImportReport(listOf("B-1"))
        }

        override suspend fun download(symbol: String): Boolean = error("Oczekiwano importu katalogu")

        override suspend fun floors(symbol: String): FloorList? = null

        override suspend fun rooms(symbol: String, floor: String): RoomList? = null
    }
}
