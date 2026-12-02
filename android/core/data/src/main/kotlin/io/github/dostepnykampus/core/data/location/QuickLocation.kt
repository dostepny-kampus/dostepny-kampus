/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.location

import io.github.dostepnykampus.core.geo.building.containingBuilding
import io.github.dostepnykampus.core.location.PositionFix
import io.github.dostepnykampus.core.location.PositionSource
import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.take

/**
 * Bieżąca pozycja telefonu ustalona do zgłoszenia szybkiego wraz z dopasowaniem do konturu budynku.
 *
 * Wymagania: US4.1, NFR-27, BR-G2
 *
 * @property point punkt w WGS84, w którym stoi osoba
 * @property accuracyMeters szacowana dokładność pozycji w metrach
 * @property isInBuilding czy pozycja leży ściśle w konturze budynku
 * @property buildingSymbol symbol budynku, w którego konturze leży pozycja; `null` poza konturem
 */
public data class QuickLocation(
    val point: GeoPoint,
    val accuracyMeters: Double,
    val isInBuilding: Boolean,
    val buildingSymbol: String? = null,
)

/** Wynik ustalania bieżącej pozycji zgłoszenia szybkiego na terenie PWr. Wymagania: NFR-23, US4.9, BR-G5 */
public sealed interface QuickLocationLookup {
    /** Trwa czekanie na pierwszy odczyt pozycji ze znaną dokładnością. */
    public data object Locating : QuickLocationLookup

    /** Odbiornik nie ustali pozycji: brak zgody, błąd odbiornika albo wyłączona lokalizacja. */
    public data object Lost : QuickLocationLookup

    /** Pozycja leży poza terenem PWr: zgłoszenia nie można wysłać. */
    public data object Outside : QuickLocationLookup

    /**
     * Pozycja na terenie PWr z dopasowanym budynkiem.
     *
     * @property location ustalona pozycja i symbol budynku
     */
    public data class Found(public val location: QuickLocation) : QuickLocationLookup
}

/**
 * Sprawdza, czy odczyt [fix] leży na terenie PWr, i dopasowuje do niego budynek z katalogu.
 *
 * Wymagania: US4.1, NFR-27, BR-G2, US4.9, BR-G5
 */
public suspend fun BuildingLookup.locateQuick(fix: PositionFix): QuickLocationLookup {
    if (!isOnGrounds(fix.point)) return QuickLocationLookup.Outside
    val inside = withBuildings { containingBuilding(fix.point, it) }
    val location =
        QuickLocation(
            point = fix.point,
            accuracyMeters = fix.accuracyMeters,
            isInBuilding = inside != null,
            buildingSymbol = inside?.symbol,
        )
    return QuickLocationLookup.Found(location)
}

/**
 * Strumień ustalania bieżącej pozycji zgłoszenia szybkiego: przy włączonej lokalizacji czeka na pierwszy odczyt
 * ze znaną dokładnością z [positions] i dopasowuje go do terenu PWr oraz budynku w [buildingLookup].
 *
 * Wymagania: US4.1, NFR-27, NFR-23, UC7, US4.9, BR-G5
 */
@OptIn(ExperimentalCoroutinesApi::class)
public fun quickLocationUpdates(
    positions: PositionSource,
    locationEnabled: Flow<Boolean?>,
    buildingLookup: BuildingLookup,
): Flow<QuickLocationLookup> =
    locationEnabled
        .filterNotNull()
        .flatMapLatest { isOn ->
            if (isOn) locateFirstFix(positions, buildingLookup) else flowOf(QuickLocationLookup.Lost)
        }

private fun locateFirstFix(positions: PositionSource, buildingLookup: BuildingLookup): Flow<QuickLocationLookup> =
    positions
        .fixes()
        .filter { it.hasAccuracy }
        .take(1)
        .map { fix -> buildingLookup.locateQuick(fix) }
        .onStart { emit(QuickLocationLookup.Locating) }
        .catch { cause ->
            if (cause !is SecurityException && cause !is IllegalArgumentException) throw cause
            emit(QuickLocationLookup.Lost)
        }
