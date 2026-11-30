/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.server

import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EvacuationExit
import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.core.network.ServerFailure

/**
 * Odpowiedź serwera bez typów klienta HTTP.
 *
 * @param T treść odpowiedzi
 */
public sealed interface ServerReply<out T> {
    /**
     * Serwer odpowiedział treścią.
     *
     * @param T treść odpowiedzi
     * @property value treść odpowiedzi
     */
    public data class Ok<T>(val value: T) : ServerReply<T>

    /** Brak połączenia z serwerem. */
    public data object Offline : ServerReply<Nothing>

    /** Serwer nie zna szukanego zasobu. */
    public data object Missing : ServerReply<Nothing>

    /**
     * Serwer odpowiedział błędem.
     *
     * @property code kod HTTP odpowiedzi
     */
    public data class Fault(val code: Int) : ServerReply<Nothing>
}

/**
 * Czy ten błąd jest chwilowy (5xx, 429) według jedynej klasyfikacji kodów [ServerFailure]: ta sama operacja
 * przejdzie później.
 *
 * Wymagania: BR-9, NFR-34
 */
public val ServerReply.Fault.isTemporary: Boolean
    get() = ServerFailure.fromCode(code) == ServerFailure.TRY_LATER

/**
 * Lista budynków z serwera z atrybucją i listą budynków mających plany pięter.
 *
 * @property source atrybucja konturów
 * @property buildings budynki w kolejności odpowiedzi
 * @property detailed symbole budynków z planami pięter; domyślnie puste
 */
public data class ServerBuildings(
    val source: String,
    val buildings: List<Building>,
    val detailed: Set<String> = emptySet(),
)

/**
 * Karta budynku podstawowego z serwera.
 *
 * @property building budynek karty
 * @property entrances wejścia budynku
 * @property evacuationExits wyjścia ewakuacyjne budynku; pusta lista, gdy serwer ich nie podał
 */
public data class ServerCard(
    val building: Building,
    val entrances: List<Entrance>,
    val evacuationExits: List<EvacuationExit> = emptyList(),
)

/** Wynik edycji zgłoszenia z wersją bazową na serwerze. Wymagania: US9.3, BR-10 */
public sealed interface ServerEdit {
    /**
     * Serwer zapisał edycję jako kolejną wersję.
     *
     * @property submission zgłoszenie po edycji
     */
    public data class Saved(val submission: Submission) : ServerEdit

    /**
     * Serwer ma inną wersję albo zgłoszenie nie pozwala na zmianę (409).
     *
     * @property server zgłoszenie w wersji z serwera
     */
    public data class Conflict(val server: Submission) : ServerEdit
}
