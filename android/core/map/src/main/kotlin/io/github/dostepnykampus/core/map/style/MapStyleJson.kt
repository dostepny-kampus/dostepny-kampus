/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.style

import io.github.dostepnykampus.core.designsystem.ZoomStop
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Odstęp w dp między krawędzią znaku na mapie a słowem obok niego. Wymagania: NFR-21 */
public const val SIGN_WORD_GAP_DP: Double = 4.0

/** Układ znaku, który rysuje się także wtedy, gdy nachodzi na inny znak. */
public val OVERLAP: Pair<String, JsonElement> = "icon-allow-overlap" to JsonPrimitive(true)

/**
 * Układ słowa obok znaku: słowo nie ma własnego marginesu kolizji, więc mieści się w odstępie od znaku z jego
 * `icon-offset` także wtedy, gdy znak ma domyślny margines kolizji MapLibre (2 dp).
 */
public val BESIDE_SIGN: Pair<String, JsonElement> = "icon-padding" to JsonPrimitive(0)

/** Warstwa stylu MapLibre o nazwie [id] i rodzaju [type] ze źródła [source]; [content] dopisuje resztę pól. */
public fun styleLayer(
    id: String,
    type: String,
    source: String? = null,
    content: JsonObjectBuilder.() -> Unit,
): JsonObject =
    buildJsonObject {
        put(key = "id", value = id)
        put(key = "type", value = type)
        source?.let { put(key = "source", value = it) }
        content()
    }

/** Warstwa linii o barwie [color] i grubości [width]; [filter] zawęża ją do części źródła. */
public fun lineLayer(
    id: String,
    source: String,
    color: String,
    width: Double,
    filter: JsonElement? = null,
): JsonObject =
    styleLayer(id, type = "line", source = source) {
        filter?.let { put(key = "filter", element = it) }
        paint("line-color" to JsonPrimitive(color), "line-width" to JsonPrimitive(width))
    }

/** Warstwa znaków z obrazem [image]; [layout] dopisuje pozostałe pola układu. */
public fun symbolLayer(
    id: String,
    source: String,
    image: JsonElement,
    vararg layout: Pair<String, JsonElement>,
): JsonObject =
    styleLayer(id, type = "symbol", source = source) {
        put(key = "layout", element = JsonObject(mapOf("icon-image" to image) + layout))
    }

/** Pole `paint` warstwy z wpisów [entries]. */
public fun JsonObjectBuilder.paint(vararg entries: Pair<String, JsonElement>) {
    put(key = "paint", element = JsonObject(entries.toMap()))
}

/** Wyrażenie stylu MapLibre: nazwa operatora [name] i jego [arguments]. */
public fun expression(name: String, vararg arguments: JsonElement): JsonArray =
    JsonArray(listOf(JsonPrimitive(name)) + arguments)

/** Wyrażenie, które czyta właściwość [name] obiektu ze źródła. */
public fun property(name: String): JsonArray = expression("get", JsonPrimitive(name))

/** Wartość rosnąca liniowo z powiększeniem między progami [stops]: wartość progu to jego pole `dp`. */
public fun byZoom(stops: List<ZoomStop>): JsonArray =
    JsonArray(listOf(JsonPrimitive("interpolate"), expression("linear"), expression("zoom")) + zoomStops(stops))

/** Progi [stops] jako na przemian powiększenie i wartość `dp`, w kolejności progów. */
internal fun zoomStops(stops: List<ZoomStop>): List<JsonElement> =
    stops.flatMap { listOf(JsonPrimitive(it.zoom), JsonPrimitive(it.dp)) }

/** Tablica liczb [values], np. współrzędne albo przesunięcie. */
public fun numbers(vararg values: Double): JsonArray = JsonArray(values.map { JsonPrimitive(it) })

/** Źródło GeoJSON stylu z danymi [data]. */
public fun geoJsonSource(data: JsonElement): JsonObject =
    buildJsonObject {
        put(key = "type", value = "geojson")
        put(key = "data", element = data)
    }
