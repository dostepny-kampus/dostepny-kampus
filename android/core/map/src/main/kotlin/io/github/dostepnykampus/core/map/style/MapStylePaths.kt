/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.style

import io.github.dostepnykampus.core.designsystem.MapaPochylnia
import io.github.dostepnykampus.core.designsystem.MapaSciezka
import io.github.dostepnykampus.core.designsystem.ZoomStop
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put

/** Źródło stylu z odcinkami ścieżek dostosowanych. Wymagania: US1.4 */
public const val PATHS_SOURCE: String = "sciezki"

/** Warstwa całej wstęgi ścieżki w barwie brzegu. Wymagania: US1.4 */
public const val PATH_EDGE_LAYER: String = "sciezki_brzeg"

/** Warstwa wnętrza ścieżki, węższa niż wstęga, więc z obu stron zostaje brzeg. Wymagania: US1.4 */
public const val PATH_INSIDE_LAYER: String = "sciezki_wnetrze"

/** Źródło stylu z punktami pochylni. Wymagania: US1.4 */
public const val RAMPS_SOURCE: String = "pochylnie"

/** Warstwa znaków pochylni. Wymagania: US1.4, NFR-21 */
public const val RAMP_SIGNS_LAYER: String = "pochylnie_znaki"

/** Warstwa słowa „Pochylnia” obok znaku pochylni. Wymagania: US1.4, NFR-21 */
public const val RAMP_WORDS_LAYER: String = "pochylnie_slowa"

/** Nazwa obrazu znaku pochylni w stylu. Wymagania: US1.4 */
public const val RAMP_SIGN_IMAGE: String = "pochylnia_znak"

/** Nazwa obrazu słowa „Pochylnia” w stylu. Wymagania: US1.4 */
public const val RAMP_WORD_IMAGE: String = "pochylnia_slowo"

/** Bok obrazu znaku pochylni w dp: największy rozmiar znaku z tokenu `mapa.pochylnia.znak_dp`. Wymagania: NFR-16 */
public val RAMP_SIGN_DP: Double = MapaPochylnia.znakDp.maxOf { it.dp }

private val ROUND = JsonObject(mapOf("line-join" to JsonPrimitive("round"), "line-cap" to JsonPrimitive("round")))

/**
 * Barwy ścieżki dostosowanej z tokenów `mapa.kolory`.
 *
 * @property edge brzeg, czyli cała wstęga (`sciezka_brzeg`)
 * @property inside wnętrze na wstędze (`sciezka_wnetrze`)
 */
public data class PathColors(val edge: String, val inside: String)

/**
 * Warstwy ścieżek dostosowanych: wstęga w barwie brzegu i węższe wnętrze na niej, od powiększenia
 * `mapa.sciezka.od_powiekszenia`, z szerokością rosnącą wykładniczo jak ulice między progami z tokenów.
 *
 * Wymagania: US1.4, NFR-16, NFR-21
 */
public fun pathLayers(colors: PathColors): List<JsonObject> =
    listOf(
        pathLayer(id = PATH_EDGE_LAYER, color = colors.edge, widths = MapaSciezka.wstegaDp),
        pathLayer(id = PATH_INSIDE_LAYER, color = colors.inside, widths = MapaSciezka.wnetrzeDp),
    )

private fun pathLayer(id: String, color: String, widths: List<ZoomStop>): JsonObject =
    styleLayer(id = id, type = "line", source = PATHS_SOURCE) {
        put(key = "minzoom", value = MapaSciezka.odPowiekszenia)
        put(key = "layout", element = ROUND)
        paint("line-color" to JsonPrimitive(color), "line-width" to growingWidth(zoomStops(widths)))
    }

/**
 * Warstwy pochylni nad ścieżkami: słowo „Pochylnia” i znak. Znak rysuje się zawsze od powiększenia
 * `mapa.pochylnia.od_powiekszenia`, a jego bok rośnie liniowo według `mapa.pochylnia.znak_dp`. Słowo stoi po prawej
 * od znaku od powiększenia `mapa.pochylnia.slowo_od_powiekszenia` i tylko wtedy, gdy mieści się bez nakładania;
 * warstwy symboli wyżej w stylu mają przed nim pierwszeństwo. Warstwa słowa leży pod warstwą znaku.
 *
 * Wymagania: US1.4, NFR-16, NFR-21
 */
public fun rampLayers(): List<JsonObject> {
    val wordOffset = numbers(RAMP_SIGN_DP / 2 + SIGN_WORD_GAP_DP, 0.0)
    val words =
        symbolLayer(
            id = RAMP_WORDS_LAYER,
            source = RAMPS_SOURCE,
            image = JsonPrimitive(RAMP_WORD_IMAGE),
            "icon-anchor" to JsonPrimitive("left"),
            "icon-offset" to wordOffset,
            BESIDE_SIGN,
        )
    val signs =
        symbolLayer(
            id = RAMP_SIGNS_LAYER,
            source = RAMPS_SOURCE,
            image = JsonPrimitive(RAMP_SIGN_IMAGE),
            OVERLAP,
            "icon-size" to byZoom(MapaPochylnia.znakDp.map { it.copy(dp = it.dp / RAMP_SIGN_DP) }),
        )
    return listOf(words to MapaPochylnia.slowoOdPowiekszenia, signs to MapaPochylnia.odPowiekszenia)
        .map { (layer, zoom) -> JsonObject(layer + ("minzoom" to JsonPrimitive(zoom))) }
}
