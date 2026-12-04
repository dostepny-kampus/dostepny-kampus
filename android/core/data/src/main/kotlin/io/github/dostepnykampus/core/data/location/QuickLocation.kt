/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.location

import io.github.dostepnykampus.core.geo.building.containingBuilding
import io.github.dostepnykampus.core.location.PositionSource
import io.github.dostepnykampus.core.model.GeoPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

private val FIRST_FIX_TIMEOUT = 10.seconds

/**
 * Bieżąca pozycja telefonu ustalona do zgłoszenia szybkiego wraz z dopasowaniem do konturu budynku.
 *
 * Wymagania: US4.1, NFR-27, BR-G2
 *
 * @property point punkt w WGS84, w którym stoi osoba
 * @property accuracyMeters szacowana dokładność pozycji w metrach; `null` przy miejscu wskazanym na mapie
 * @property isInBuilding czy pozycja leży ściśle w konturze budynku
 * @property buildingSymbol symbol budynku, w którego konturze leży pozycja; `null` poza konturem
 */
public data class QuickLocation(
    val point: GeoPoint,
    val accuracyMeters: Double?,
    val isInBuilding: Boolean,
    val buildingSymbol: String? = null,
)

/** Wynik ustalania bieżącej pozycji zgłoszenia szybkiego na terenie PWr. Wymagania: NFR-23, US4.9, BR-G5 */
public sealed interface QuickLocationLookup {
    /** Trwa czekanie na pierwszy odczyt pozycji ze znaną dokładnością. */
    public data object Locating : QuickLocationLookup

    /** Brak pozycji: brak odczytu w 10 s, brak zgody, błąd odbiornika albo wyłączona lokalizacja. */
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
 * Sprawdza, czy [point] z odczytu o dokładności [accuracyMeters] albo wskazany na mapie (`null`) leży na terenie PWr,
 * i dopasowuje do niego budynek z katalogu.
 *
 * Wymagania: US4.1, NFR-27, BR-G2, US4.9, BR-G5, NFR-23
 */
public suspend fun BuildingLookup.locateQuick(point: GeoPoint, accuracyMeters: Double?): QuickLocationLookup {
    if (!isOnGrounds(point)) return QuickLocationLookup.Outside
    val inside = withBuildings { containingBuilding(point, it) }
    val location =
        QuickLocation(
            point = point,
            accuracyMeters = accuracyMeters,
            isInBuilding = inside != null,
            buildingSymbol = inside?.symbol,
        )
    return QuickLocationLookup.Found(location)
}

/**
 * Strumień ustalania bieżącej pozycji zgłoszenia szybkiego: przy włączonej lokalizacji czeka do 10 s na pierwszy
 * odczyt ze znaną dokładnością z [positions] i dopasowuje go do terenu PWr oraz budynku w [buildingLookup].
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
    flow {
        emit(QuickLocationLookup.Locating)
        val fix =
            withTimeoutOrNull(FIRST_FIX_TIMEOUT) {
                positions.fixes().firstOrNull { it.hasAccuracy } ?: awaitCancellation()
            }
        emit(fix?.let { buildingLookup.locateQuick(it.point, it.accuracyMeters) } ?: QuickLocationLookup.Lost)
    }.catch { cause ->
        if (cause !is SecurityException && cause !is IllegalArgumentException) throw cause
        emit(QuickLocationLookup.Lost)
    }
