/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import io.github.dostepnykampus.core.map.style.expression
import io.github.dostepnykampus.core.map.style.paint
import io.github.dostepnykampus.core.map.style.property
import io.github.dostepnykampus.core.map.style.styleLayer
import io.github.dostepnykampus.core.model.room.RoomCategory
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put
import kotlin.math.ceil

private const val PATTERN_TILE_DP = 8f
private const val STRIPE_WIDTH_DP = 1.5f
private const val DOT_RADIUS_DP = 1.6f

/** Grupy funkcji ze wzorem na planie: klatka schodowa w kreski, toaleta dostosowana w kropki. Wymagania: US16.1 */
internal val PLAN_PATTERN_CATEGORIES: List<RoomCategory> =
    listOf(RoomCategory.STAIRCASE, RoomCategory.ACCESSIBLE_TOILET)

/** Identyfikator warstwy wzoru grupy [category] na planie. Wymagania: US16.1 */
internal fun planPatternLayer(category: RoomCategory): String = "plan_wzor_${category.name}"

/** Nazwa obrazu wzoru grupy [category] na planie. Wymagania: US16.1 */
internal fun planPatternImage(category: RoomCategory): String = "wzor planu: ${category.name}"

/** Filtr pomieszczeń grupy [category] piętra [floor]; bez piętra nie przepuszcza niczego. Wymagania: US16.1 */
internal fun planPatternFilter(floor: String?, category: RoomCategory): JsonElement =
    expression(
        "all",
        planFilter(floor = floor, kind = ROOM),
        expression("==", property(CATEGORY), JsonPrimitive(category.name)),
    )

/**
 * Warstwy wzoru planu z obrazem [planPatternImage] nad salami i pod znakami; filtr każdej warstwy pokazuje
 * grupę tylko na piętrze [floor].
 *
 * Wymagania: US16.1
 */
internal fun planPatternLayers(floor: String?): List<JsonObject> =
    PLAN_PATTERN_CATEGORIES.map { category ->
        styleLayer(id = planPatternLayer(category), type = "fill", source = PLAN_SOURCE) {
            put(key = "filter", element = planPatternFilter(floor = floor, category = category))
            paint("fill-pattern" to JsonPrimitive(planPatternImage(category)))
        }
    }

/**
 * Obrazy wzorów planu w barwach [images]: kreski `p_wzor` na `p_inne` dla klatki schodowej i kropki `p_wzor` na
 * `p_wc` dla toalety dostosowanej, w gęstości ekranu z [images].
 *
 * Wymagania: US16.1, NFR-21
 */
internal fun planPatternImages(images: MapImages): Map<String, Bitmap> =
    mapOf(
        planPatternImage(RoomCategory.STAIRCASE) to stripesTile(images),
        planPatternImage(RoomCategory.ACCESSIBLE_TOILET) to dotsTile(images),
    )

private fun stripesTile(images: MapImages): Bitmap {
    val size = tileSize(images.density)
    val bitmap = tile(size = size, background = images.colors.pInne)
    val paint = inkPaint(ink = images.colors.pWzor, strokeWidth = STRIPE_WIDTH_DP * images.density)
    Canvas(bitmap).drawLine(0f, size.toFloat(), size.toFloat(), 0f, paint)
    return bitmap
}

private fun dotsTile(images: MapImages): Bitmap {
    val size = tileSize(images.density)
    val bitmap = tile(size = size, background = images.colors.pWc)
    val paint = inkPaint(ink = images.colors.pWzor, strokeWidth = images.density)
    Canvas(bitmap).drawCircle(size / 2f, size / 2f, DOT_RADIUS_DP * images.density, paint)
    return bitmap
}

private fun tileSize(density: Float): Int = ceil(PATTERN_TILE_DP * density).toInt()

private fun tile(size: Int, background: Color): Bitmap =
    createBitmap(size, size).also { bitmap -> bitmap.eraseColor(background.toArgb()) }

private fun inkPaint(ink: Color, strokeWidth: Float): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink.toArgb()
        this.strokeWidth = strokeWidth
    }
