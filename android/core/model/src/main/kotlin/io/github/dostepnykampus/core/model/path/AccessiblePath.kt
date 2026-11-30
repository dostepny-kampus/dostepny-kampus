/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.model.path

import io.github.dostepnykampus.core.model.GeoPoint

/**
 * Odcinek ścieżki dostosowanej z mapy kampusu PWr.
 *
 * Wymagania: US1.4
 *
 * @property id identyfikator odcinka z danych PWr
 * @property line przebieg odcinka, co najmniej dwa punkty
 * @property remarks uwaga odcinka z danych PWr, np. „Na ścieżkę wystaje krzak”; `null`, gdy odcinek jej nie ma
 */
public data class AccessiblePath(val id: String, val line: List<GeoPoint>, val remarks: String? = null)

/**
 * Pochylnia z mapy kampusu PWr: miejsce zmiany poziomu na ścieżce dostosowanej.
 *
 * Wymagania: US1.4
 *
 * @property id identyfikator pochylni z danych PWr
 * @property location położenie pochylni
 */
public data class Ramp(val id: String, val location: GeoPoint)

/**
 * Odcinki ścieżek dostosowanych i pochylnie z jednego importu danych PWr.
 *
 * @property paths odcinki według identyfikatora
 * @property ramps pochylnie według identyfikatora
 */
public data class PathNetwork(val paths: List<AccessiblePath>, val ramps: List<Ramp>) {
    /** Stałe sieci ścieżek. */
    public companion object {
        /** Brak odcinków i pochylni: przed pierwszym pobraniem i bez kopii. */
        public val EMPTY: PathNetwork = PathNetwork(paths = emptyList(), ramps = emptyList())
    }
}

/**
 * Odcinki ścieżek dostosowanych i pochylnie z atrybucją źródła.
 *
 * @property source atrybucja danych, np. „Politechnika Wrocławska”
 * @property network odcinki i pochylnie
 */
public data class AccessiblePathList(val source: String, val network: PathNetwork)
