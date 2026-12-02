/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.location

import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.geo.PwrGrounds
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.Entrance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Budynki z katalogu i teren PWr dla obliczeń położenia w modelach widoku, poza wątkiem głównym.
 *
 * Wymagania: BR-G5, US4.9
 *
 * @param catalog katalog budynków z konturami
 * @param computeContext wątek obliczeń położenia
 * @param isPointOnGrounds warunek, czy punkt leży na terenie, na którym wolno złożyć zgłoszenie
 */
public class BuildingLookup(
    private val catalog: BuildingCatalogRepository,
    private val computeContext: CoroutineContext,
    private val isPointOnGrounds: (GeoPoint) -> Boolean = PwrGrounds::covers,
) {
    /** Wynik [compute] na bieżących budynkach katalogu, liczony w kontekście obliczeń. */
    public suspend fun <T> withBuildings(compute: (List<Building>) -> T): T {
        val buildings = currentBuildings()
        return withContext(computeContext) { compute(buildings) }
    }

    /** Czy [point] leży na terenie PWr (wewnątrz granicy albo na jej linii), liczone w kontekście obliczeń. */
    public suspend fun isOnGrounds(point: GeoPoint): Boolean =
        withContext(computeContext) { isPointOnGrounds(point) }

    /** Wejście [id] z katalogu; `null`, gdy katalog go nie ma. Wymagania: US4.6, BR-8 */
    public suspend fun entrance(id: String): Entrance? =
        catalog
            .catalogUpdates()
            .first()
            .entrances
            .firstOrNull { it.id == id }

    private suspend fun currentBuildings(): List<Building> = catalog.catalogUpdates().first().buildings
}
