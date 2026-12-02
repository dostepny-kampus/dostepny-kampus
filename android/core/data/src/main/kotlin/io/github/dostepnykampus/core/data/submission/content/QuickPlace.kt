/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.submission.content

import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.core.model.submission.SubmissionKind

/**
 * Miejsce zgłoszenia szybkiego: bieżąca pozycja, punkt wejścia albo punkt obiektu planu.
 *
 * Wymagania: US4.1, NFR-27, BR-G2, BR-8, BR-14, US4.6
 *
 * @property point miejsce, w którym stoi osoba, albo punkt wejścia lub obiektu planu
 * @property accuracyMeters dokładność pozycji w metrach; `null` przy punkcie wejścia albo obiektu planu
 * @property isInBuilding czy miejsce leży w konturze budynku
 * @property floorId piętro wejścia albo obiektu planu; `null` przy bieżącej pozycji
 * @property entranceId wejście, od którego pochodzi miejsce; `null` przy bieżącej pozycji
 */
public data class QuickPlace(
    val point: GeoPoint,
    val accuracyMeters: Double?,
    val isInBuilding: Boolean,
    val floorId: String? = null,
    val entranceId: String? = null,
)

/**
 * Piętro z odpowiedzi na pytanie o piętro: piętro z danych PWr [floorId] albo numer [number]; `null` to „Nie wiem”
 * albo brak pytania.
 *
 * Wymagania: BR-14, US7.2
 */
public fun answeredFloor(floorId: String?, number: Int?): SubmissionFloor? =
    when {
        floorId != null -> SubmissionFloor(floorId = floorId)
        number != null -> SubmissionFloor(number = number)
        else -> null
    }

/**
 * Treść zgłoszenia szybkiego z grupą barier [group] i zdjęciami [photoIds] w miejscu [place]; budynek ustala serwer.
 * Piętro wejścia albo obiektu planu ma pierwszeństwo przed odpowiedzią [floor]. Poza konturem zgłoszenie idzie bez
 * piętra, także gdy osoba je wybrała, zanim telefon ustalił pozycję. Wejście z miejsca ma pierwszeństwo przed
 * [entranceId] z „Zgłoś barierę przy wejściu”.
 *
 * Wymagania: BR-14, US4.6, BR-8, US4.3
 */
public fun quickContent(
    group: BarrierGroup,
    photoIds: List<String>,
    place: QuickPlace,
    floor: SubmissionFloor? = null,
    entranceId: String? = null,
): SubmissionContent =
    SubmissionContent(
        kind = SubmissionKind.QUICK,
        location = place.point,
        photoIds = photoIds,
        accuracyMeters = place.accuracyMeters,
        floor = place.floorId?.let { SubmissionFloor(floorId = it) } ?: floor.takeIf { place.isInBuilding },
        barrierGroup = group,
        entranceId = place.entranceId ?: entranceId,
    )
