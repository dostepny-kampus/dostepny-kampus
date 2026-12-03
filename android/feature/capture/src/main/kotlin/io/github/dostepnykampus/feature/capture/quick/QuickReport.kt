/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import io.github.dostepnykampus.core.data.location.QuickLocation
import io.github.dostepnykampus.core.data.submission.content.QuickPlace
import io.github.dostepnykampus.core.data.submission.content.answeredFloor
import io.github.dostepnykampus.core.data.submission.content.quickContent
import io.github.dostepnykampus.core.data.submission.sync.PendingPhotoDraft
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import io.github.dostepnykampus.feature.capture.navigation.ReportPlace
import io.github.dostepnykampus.feature.capture.navigation.ReportRoute

/**
 * Zgłoszenie szybkie V4 po kroku 2: zdjęcie, grupa barier i odpowiedź na pytanie o piętro.
 *
 * Wymagania: US4.1, US4.3, US4.5, BR-14, US4.6
 *
 * @property photo zdjęcie z kroku 1
 * @property group grupa barier z kroku 2
 * @property floorNumber piętro z kroku 2; `null` to „Nie wiem” albo brak pytania
 * @property floorId piętro z danych PWr w budynku szczegółowym zamiast [floorNumber]
 * @property floorLabel etykieta piętra [floorId] do podsumowania w kroku 3
 * @property entranceId wejście z „Zgłoś barierę przy wejściu”; `null`, gdy zgłoszenie zaczęło się z mapy
 */
data class QuickReport(
    val photo: PendingPhotoDraft,
    val group: BarrierGroup,
    val floorNumber: Int? = null,
    val floorId: String? = null,
    val floorLabel: String? = null,
    val entranceId: String? = null,
)

/**
 * Miejsce zgłoszenia szybkiego: bieżąca pozycja albo punkt wejścia wybranego w arkuszu wejścia.
 *
 * Wymagania: US4.1, NFR-27, BR-G2, BR-8, US4.6
 *
 * @property point miejsce, w którym stoi Odwiedzający, albo punkt wejścia
 * @property accuracyMeters dokładność pozycji w metrach; `null` przy punkcie wejścia
 * @property isInBuilding czy pozycja leży w konturze budynku; przy wejściu prawda
 * @property buildingSymbol budynek, w którego konturze leży pozycja, albo budynek wejścia
 * @property entrance wejście, od którego pochodzi miejsce; `null` przy bieżącej pozycji
 * @property place obiekt planu, od którego pochodzi miejsce; `null` przy bieżącej pozycji
 * @property isPicked czy miejsce wskazano na mapie, bo telefon nie ustalił pozycji
 */
data class QuickPosition(
    val point: GeoPoint,
    val accuracyMeters: Double?,
    val isInBuilding: Boolean,
    val buildingSymbol: String? = null,
    val entrance: Entrance? = null,
    val place: ReportPlace? = null,
    val isPicked: Boolean = false,
)

/** Pozycja z `:core:data` jako miejsce zgłoszenia szybkiego V4 bez wybranego wejścia ani obiektu planu. */
internal fun QuickLocation.toQuickPosition(): QuickPosition =
    QuickPosition(
        point = point,
        accuracyMeters = accuracyMeters,
        isInBuilding = isInBuilding,
        buildingSymbol = buildingSymbol,
    )

/**
 * Miejsce zgłoszenia w punkcie wejścia [entrance], z jego budynkiem.
 *
 * Wymagania: BR-8, US4.6
 */
fun entrancePosition(entrance: Entrance): QuickPosition =
    QuickPosition(
        point = entrance.location,
        accuracyMeters = null,
        isInBuilding = true,
        buildingSymbol = entrance.buildingSymbol,
        entrance = entrance,
    )

/**
 * Miejsce zgłoszenia w punkcie obiektu planu [place], z jego budynkiem i piętrem planu.
 *
 * Wymagania: BR-8, BR-14, US4.6
 */
fun placePosition(place: ReportPlace): QuickPosition =
    QuickPosition(
        point = GeoPoint(longitude = place.longitude, latitude = place.latitude),
        accuracyMeters = null,
        isInBuilding = true,
        buildingSymbol = place.buildingSymbol,
        place = place,
    )

/**
 * Czy krok 2 pyta o piętro po wyborze grupy: w konturze budynku i przy każdej grupie poza „Coś innego”.
 * Gdy pozycja jeszcze nie jest znana ([isInBuilding] `null`), pyta jak w konturze.
 *
 * Wymagania: BR-14
 */
fun BarrierGroup.asksFloor(isInBuilding: Boolean?): Boolean = this != BarrierGroup.OTHER && isInBuilding != false

/**
 * Treść zgłoszenia szybkiego z miejscem [position]; budynek ustala serwer. Poza konturem zgłoszenie idzie bez
 * piętra, także gdy Odwiedzający je wybrał, zanim telefon ustalił pozycję. Przy wejściu wybranym w arkuszu wejścia
 * zgłoszenie ma punkt i piętro wejścia oraz jego identyfikator, a przy obiekcie planu jego punkt i piętro planu.
 * Treść składa wspólna fabryka [quickContent] z `:core:data`, której używa też dialog głosowy.
 *
 * Wymagania: BR-14, US4.6, BR-8
 */
fun QuickReport.content(position: QuickPosition): SubmissionContent =
    quickContent(
        group = group,
        photoIds = listOf(photo.photoId),
        place =
            QuickPlace(
                point = position.point,
                accuracyMeters = position.accuracyMeters,
                isInBuilding = position.isInBuilding,
                floorId = position.entrance?.floorId ?: position.place?.floorId,
                entranceId = position.entrance?.id,
            ),
        floor = answeredFloor(floorId = floorId, number = floorNumber),
        entranceId = entranceId,
    )

/** Zgłoszenie z danych kroków 1 i 2 albo `null`, gdy wpis historii ich nie ma. */
internal fun ReportRoute.quickReport(): QuickReport? {
    val id = photoId
    val path = photoPath
    val chosen = group
    return if (id != null && path != null && chosen != null) {
        QuickReport(
            photo = PendingPhotoDraft(photoId = id, path = path),
            group = chosen,
            floorNumber = floorNumber,
            floorId = floorId,
            floorLabel = floorLabel,
            entranceId = entranceId,
        )
    } else {
        null
    }
}
