/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * V1 Mapa kampusu: ekran startowy, jedyny bez „Wstecz” (wymagania wspólne). [focus] to budynek albo
 * wejście do zaznaczenia przy otwarciu, np. po „Pokaż na mapie” na V2 albo „Wstecz” z V2.
 *
 * Wymagania: US1.2, US1.1, US2.1
 */
@Serializable
data class MapRoute(val focus: MapFocus? = null) : NavKey

/** Co V1 zaznacza na mapie. */
@Serializable
sealed interface MapFocus {
    /**
     * Budynek do zaznaczenia na V1, z planem piętra, wyróżnioną salą albo arkuszem znaku planu.
     *
     * Wymagania: US2.9, US16.1, US18.1, US4.6, NFR-19
     *
     * @property symbol symbol budynku, np. `C-13`
     * @property command tożsamość polecenia „Pokaż budynek na mapie”, po którym kamera staje na budynku; każde
     *   dotknięcie przycisku dostaje inną. `null`: budynek jest tylko zaznaczony, a widok zostaje
     * @property floor piętro planu do pokazania; budynek z piętrem nie jest zaznaczony. `null` zostawia piętro
     *   wybrane przez plan i zaznaczenie
     * @property room identyfikator sali z danych planu, wyróżnionej na planie; `null` bez wyróżnienia
     * @property sign pomieszczenie znaku planu na piętrze [floor], którego arkusz otwiera się raz na zaznaczenie,
     *   gdy plan pokaże ten znak, i wraca do karty budynku [symbol]; `null` bez arkusza znaku
     * @property isRoomCard sala [room] z piętra [floor] otwiera raz na zaznaczenie kartę sali, tę samą co wynik
     *   wyszukiwania sali
     */
    @Serializable
    data class Building(
        val symbol: String,
        val command: Long? = null,
        val floor: String? = null,
        val room: String? = null,
        val sign: String? = null,
        val isRoomCard: Boolean = false,
    ) : MapFocus

    /**
     * Wejście o identyfikatorze [id] z danych wejść, pokazane z ekranu budynku [buildingSymbol]; TalkBack
     * czyta ten budynek także dla wejścia wspólnego kilku budynków. [isFullSheet]: ekran budynku był od razu na
     * cały ekran, więc arkusz tego wejścia też otwiera się na cały ekran.
     *
     * Wymagania: BR-25, NFR-19
     */
    @Serializable
    data class Entrance(val id: String, val buildingSymbol: String, val isFullSheet: Boolean = false) : MapFocus
}

/**
 * V2 Karta budynku o symbolu [symbol]. [isDirect]: karta otwarta od razu na pełnym ekranie, bez
 * małej karty, bo budynek wybrano z listy przy TalkBack. [isExpanded] to wysokość rozwinięta, a [scroll]
 * i [scrollOffset] to pierwsza widoczna grupa treści i jej przesunięcie w px, od których karta startuje.
 *
 * Wymagania: US2, US3.2, NFR-19, US2.8
 */
@Serializable
data class BuildingRoute(
    val symbol: String,
    val isDirect: Boolean = false,
    val isExpanded: Boolean = false,
    val scroll: Int = 0,
    val scrollOffset: Int = 0,
) : NavKey
