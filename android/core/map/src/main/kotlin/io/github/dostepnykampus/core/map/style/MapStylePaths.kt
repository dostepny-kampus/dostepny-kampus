/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.style

import io.github.dostepnykampus.core.designsystem.MapaPochylnia
import io.github.dostepnykampus.core.designsystem.MapaSciezka
import io.github.dostepnykampus.core.designsystem.ZoomStop
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** Źródło stylu z odcinkami ścieżek dostosowanych. Wymagania: US1.4 */
public const val PATHS_SOURCE: String = "sciezki"

/** Warstwa całej wstęgi ścieżki w barwie brzegu. Wymagania: US1.4 */
public const val PATH_EDGE_LAYER: String = "sciezki_brzeg"

/** Warstwa wnętrza ścieżki, węższa niż wstęga, więc z obu stron zostaje brzeg. Wymagania: US1.4 */
public const val PATH_INSIDE_LAYER: String = "sciezki_wnetrze"

/** Warstwa poprzecznych kresek na wnętrzu odcinka zablokowanego. Wymagania: US1.3, US1.4, NFR-21 */
public const val PATH_BLOCKED_LAYER: String = "sciezki_zablokowane"

/** Właściwość odcinka w [PATHS_SOURCE]: prawda dla odcinka z przyjętą „Blokadą”. Wymagania: US1.3, US1.4 */
public const val PATH_BLOCKED: String = "zablokowany"

/** Źródło stylu z punktami pochylni. Wymagania: US1.4 */
public const val RAMPS_SOURCE: String = "pochylnie"

/** Właściwość linii ścieżki, punktu pochylni i znaku uwagi z identyfikatorem z danych PWr. */
public const val PATH_ID: String = "id"

/** Warstwa znaków pochylni. Wymagania: US1.4, NFR-21 */
public const val RAMP_SIGNS_LAYER: String = "pochylnie_znaki"

/** Warstwa słowa „Pochylnia” obok znaku pochylni. Wymagania: US1.4, NFR-21 */
public const val RAMP_WORDS_LAYER: String = "pochylnie_slowa"

/** Nazwa obrazu znaku pochylni w stylu. Wymagania: US1.4 */
public const val RAMP_SIGN_IMAGE: String = "pochylnia_znak"

/** Nazwa obrazu słowa „Pochylnia” w stylu. Wymagania: US1.4 */
public const val RAMP_WORD_IMAGE: String = "pochylnia_slowo"

/** Źródło stylu z punktami w połowie odcinków ścieżek, które mają uwagę w danych PWr. Wymagania: US1.4 */
public const val REMARKS_SOURCE: String = "uwagi_sciezek"

/** Warstwa znaków „Uwaga na ścieżce”. Wymagania: US1.4, NFR-21 */
public const val REMARK_SIGNS_LAYER: String = "uwagi_sciezek_znaki"

/** Nazwa obrazu znaku „Uwaga na ścieżce” w stylu. Wymagania: US1.4 */
public const val REMARK_SIGN_IMAGE: String = "uwaga_sciezki_znak"

/** Bok obrazu znaku pochylni w dp: największy rozmiar znaku z tokenu `mapa.pochylnia.znak_dp`. Wymagania: NFR-16 */
public val RAMP_SIGN_DP: Double = MapaPochylnia.znakDp.maxOf { it.dp }

private const val MIN_ZOOM = "minzoom"

private val ROUND = JsonObject(mapOf("line-join" to JsonPrimitive("round"), "line-cap" to JsonPrimitive("round")))

private val FLAT_DASHES = JsonObject(mapOf("line-cap" to JsonPrimitive("butt")))

/**
 * Barwy ścieżki dostosowanej z tokenów `mapa.kolory`.
 *
 * @property edge brzeg, czyli cała wstęga (`sciezka_brzeg`)
 * @property inside wnętrze na wstędze (`sciezka_wnetrze`)
 * @property blocked kreski na wnętrzu odcinka zablokowanego (`tusz`)
 */
public data class PathColors(val edge: String, val inside: String, val blocked: String)

/**
 * Warstwy ścieżek dostosowanych: wstęga w barwie brzegu i węższe wnętrze na niej, od powiększenia
 * `mapa.sciezka.od_powiekszenia`, z szerokością rosnącą wykładniczo jak ulice między progami z tokenów. Na wnętrzu
 * odcinka z właściwością [PATH_BLOCKED] leżą poprzeczne kreski o długości i przerwie z tokenów
 * `mapa.sciezka.kreska_szerokosci` i `przerwa_szerokosci`, liczonych w szerokościach wnętrza.
 *
 * Wymagania: US1.3, US1.4, NFR-16, NFR-21
 */
public fun pathLayers(colors: PathColors): List<JsonObject> =
    listOf(
        pathLayer(id = PATH_EDGE_LAYER, color = colors.edge, widths = MapaSciezka.wstegaDp),
        pathLayer(id = PATH_INSIDE_LAYER, color = colors.inside, widths = MapaSciezka.wnetrzeDp),
        blockedLayer(colors.blocked),
    )

private fun blockedLayer(color: String): JsonObject {
    val inside = pathLayer(id = PATH_BLOCKED_LAYER, color = color, widths = MapaSciezka.wnetrzeDp)
    val dashes = numbers(MapaSciezka.kreskaSzerokosci, MapaSciezka.przerwaSzerokosci)
    val paint = JsonObject(inside.getValue("paint").jsonObject + ("line-dasharray" to dashes))
    val filter = expression("==", property(PATH_BLOCKED), JsonPrimitive(true))
    return JsonObject(inside + mapOf("filter" to filter, "layout" to FLAT_DASHES, "paint" to paint))
}

private fun pathLayer(id: String, color: String, widths: List<ZoomStop>): JsonObject =
    styleLayer(id = id, type = "line", source = PATHS_SOURCE) {
        put(key = MIN_ZOOM, value = MapaSciezka.odPowiekszenia)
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
            "icon-size" to scaleToRampSignSize(),
        )
    return listOf(words to MapaPochylnia.slowoOdPowiekszenia, signs to MapaPochylnia.odPowiekszenia)
        .map { (layer, zoom) -> JsonObject(layer + (MIN_ZOOM to JsonPrimitive(zoom))) }
}

/**
 * Warstwa znaków „Uwaga na ścieżce” nad pochylniami: znak bez słowa, rysowany zawsze, od powiększenia i w rozmiarach
 * znaku pochylni (`mapa.pochylnia.od_powiekszenia`, `mapa.pochylnia.znak_dp`), bo obraz ma ten sam bok
 * [RAMP_SIGN_DP].
 *
 * Wymagania: US1.4, NFR-16, NFR-21
 */
public fun remarkLayer(): JsonObject {
    val signs =
        symbolLayer(
            id = REMARK_SIGNS_LAYER,
            source = REMARKS_SOURCE,
            image = JsonPrimitive(REMARK_SIGN_IMAGE),
            OVERLAP,
            "icon-size" to scaleToRampSignSize(),
        )
    return JsonObject(signs + (MIN_ZOOM to JsonPrimitive(MapaPochylnia.odPowiekszenia)))
}

private fun scaleToRampSignSize(): JsonElement = byZoom(MapaPochylnia.znakDp.map { it.copy(dp = it.dp / RAMP_SIGN_DP) })
