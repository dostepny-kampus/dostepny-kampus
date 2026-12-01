/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.geo.toPosition
import io.github.dostepnykampus.core.map.style.OVERLAP
import io.github.dostepnykampus.core.map.style.RAMP_SIGN_DP
import io.github.dostepnykampus.core.map.style.expression
import io.github.dostepnykampus.core.map.style.numbers
import io.github.dostepnykampus.core.map.style.property
import io.github.dostepnykampus.core.map.style.symbolLayer
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.campus.BARRIER_BUILDING
import io.github.dostepnykampus.feature.map.campus.BARRIER_FLOOR
import io.github.dostepnykampus.feature.map.campus.BARRIER_ID
import io.github.dostepnykampus.feature.map.campus.BARRIER_OFFSET
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.MapSelection
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.featureCollection
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.Geometry
import org.maplibre.spatialk.geojson.Point

/** Źródło stylu z punktem zaznaczonym pinezką. Wymagania: US3.3, US1.5 */
internal const val CHOSEN_SOURCE = "wejscie"

internal val CAPTION_OFFSET_DP: Double = ENTRANCE_MARK_DP / 2.0 + 2
private const val FEATURES = "features"
private const val PROPERTIES = "properties"
private const val IMAGE = "image"
private const val ICON_OFFSET = "icon-offset"
private const val LITERAL = "literal"
internal const val BARRIER_CAPTION_OFFSET = "caption_offset"

internal val PLAN_CAPTION_OFFSET_DP: Double = PLAN_SIGN_DP / 2 + 2
internal val REMARK_CAPTION_OFFSET_DP: Double = RAMP_SIGN_DP / 2 + 2

/** Odstęp podpisu bariery poniżej jej punktu w dp, większy dla znaku ze znakiem „?” na planie. */
internal fun barrierCaptionGap(isUnknownOnPlan: Boolean): Double =
    (if (isUnknownOnPlan) BARRIER_NO_FLOOR_DP else BARRIER_SIGN_DP) / 2.0 + 2

internal data class ChosenPoint(
    val data: JsonObject,
    val barrierCaptionOffset: Double? = null,
    val captionGap: Double = CAPTION_OFFSET_DP,
)

private fun labelledPoint(location: GeoPoint, label: String): JsonObject {
    val properties =
        buildJsonObject {
            put(key = LABEL, value = label)
            put(key = IMAGE, value = pointCaptionImage(label))
        }
    val point = Point(location.toPosition())
    val features: List<Feature<Geometry, JsonObject?>> = listOf(Feature(point, properties))
    return featureCollection(features).points().single().jsonObject
}

/**
 * Zaznaczony punkt z [selection] i odpowiadający mu podpis: wejście, znak planu, znak uwagi na ścieżce, pochylnia
 * albo bariera. Podpis znaku planu, znaku uwagi i pochylni stoi pod znakiem. Wymagania: US3.3, US1.5, US16.1, US1.4
 */
internal fun CampusMapData.chosenPoint(selection: MapSelection): ChosenPoint {
    val point =
        selection.entrance?.let { ChosenPoint(labelledPoint(it.location, it.label)) }
            ?: selection.planSign?.let { sign ->
                ChosenPoint(labelledPoint(sign.location, sign.label), captionGap = PLAN_CAPTION_OFFSET_DP)
            }
            ?: selection.pathSign?.let { sign ->
                ChosenPoint(labelledPoint(sign.location, sign.label), captionGap = REMARK_CAPTION_OFFSET_DP)
            }
            ?: barrierPoint(selection)
    val collection =
        buildJsonObject {
            put(key = "type", value = "FeatureCollection")
            put(FEATURES, JsonArray(listOfNotNull(point?.data)))
        }
    return point?.copy(data = collection) ?: ChosenPoint(collection)
}

private fun CampusMapData.barrierPoint(selection: MapSelection): ChosenPoint? {
    val id = selection.barrier
    val label = selection.barrierCaption
    if (id == null || label == null) return null
    val point = barriers.points().firstOrNull { it.jsonObject.properties()[BARRIER_ID] == JsonPrimitive(id) }
    return point?.run { jsonObject.withCaption(label, selection.plan) }
}

private fun JsonElement.points(): JsonArray = jsonObject.getValue(FEATURES).jsonArray

private fun JsonObject.properties(): JsonObject = getValue(PROPERTIES).jsonObject

private fun JsonObject.withCaption(label: String, plan: ShownPlan?): ChosenPoint? {
    val properties = properties()
    val floor = properties[BARRIER_FLOOR]?.run { jsonPrimitive.content }
    val building = properties[BARRIER_BUILDING]?.run { jsonPrimitive.content }
    val isOnPlan = plan != null && plan.building == building
    if (isOnPlan && floor != null && floor != plan.floor) return null
    val gap = barrierCaptionGap(isUnknownOnPlan = isOnPlan && floor == null)
    val offset = properties[BARRIER_OFFSET]?.jsonArray
    val x = offset?.run { get(0).jsonPrimitive.double } ?: 0.0
    val y = offset?.run { get(1).jsonPrimitive.double } ?: 0.0
    val caption = numbers(x, y + gap)
    val captionProperties =
        buildJsonObject {
            properties.forEach { (key, value) -> put(key, value) }
            put(key = LABEL, value = label)
            put(key = IMAGE, value = pointCaptionImage(label))
            put(BARRIER_CAPTION_OFFSET, caption)
        }
    return ChosenPoint(JsonObject(this + (PROPERTIES to captionProperties)), gap)
}

/** Warstwy zaznaczenia punktu: pinezka czubkiem w znaku i podpis pod znakiem. Wymagania: US3.3, US1.5 */
internal fun chosenLayers(look: SelectionLook): List<JsonObject> {
    val pin = JsonPrimitive(ENTRANCE_PIN_IMAGE)
    val caption = property(IMAGE)
    val below = "icon-anchor" to JsonPrimitive("bottom")
    val above = "icon-anchor" to JsonPrimitive("top")
    return listOf(
        symbolLayer(
            id = ENTRANCE_PIN_LAYER,
            source = CHOSEN_SOURCE,
            image = pin,
            below,
            OVERLAP,
            ICON_OFFSET to pinOffset(look),
        ),
        symbolLayer(
            id = ENTRANCE_CAPTION_LAYER,
            source = CHOSEN_SOURCE,
            image = caption,
            above,
            OVERLAP,
            ICON_OFFSET to captionOffset(look),
        ),
    )
}

internal fun pinOffset(look: SelectionLook): JsonElement =
    if (look.chosenPoint.barrierCaptionOffset != null) {
        look.besideEntrance.signOffset()
    } else {
        expression(LITERAL, numbers(0.0, 0.0))
    }

internal fun captionOffset(look: SelectionLook): JsonElement =
    look.chosenPoint.barrierCaptionOffset?.let(look.besideEntrance::captionOffset)
        ?: expression(LITERAL, numbers(0.0, look.chosenPoint.captionGap))
