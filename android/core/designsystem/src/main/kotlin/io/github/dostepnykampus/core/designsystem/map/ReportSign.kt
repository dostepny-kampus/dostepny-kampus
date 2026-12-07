/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.map

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.dostepnykampus.core.designsystem.MapColors
import kotlin.math.roundToInt

private const val SIGN_WIDTH = 31f
private const val SIGN_HEIGHT = 44f
private const val SHEET_BOTTOM = 34f
private const val FOLD = 8f
private const val OUTLINE = 1.5f
private const val INSET = OUTLINE / 2f
private const val LINE_STROKE = 2.5f
private const val LINE_START = 7f
private const val LINE_END = 24f
private const val FIRST_LINE_Y = 19f
private const val SECOND_LINE_Y = 26f
private const val TIP_X = SIGN_WIDTH / 2f
private const val TIP_HALF = 4.5f

/**
 * Znak „zgłoszenie do sprawdzenia” na mapie jako obraz 31 × 44 dp przy gęstości [density]: kartka `tusz` z zagiętym
 * prawym górnym rogiem i dwiema poziomymi kreskami, z ostrzem w dół. Ostrze kończy się w dolnym środku obrazu,
 * w punkcie zgłoszenia. Kreski, róg i obrys mają barwę `papier` z [colors].
 *
 * Wymagania: US10.4, NFR-16, NFR-21
 *
 * @param density liczba pikseli na dp
 * @param colors barwy mapy motywu
 */
public fun mapReportSignImage(density: Float, colors: MapColors): Bitmap {
    val width = (SIGN_WIDTH * density).roundToInt()
    val height = (SIGN_HEIGHT * density).roundToInt()
    val image = ImageBitmap(width = width, height = height)
    CanvasDrawScope().draw(
        density = Density(density = 1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(image),
        size = Size(width = width.toFloat(), height = height.toFloat()),
    ) {
        scale(scale = density, pivot = Offset.Zero) { drawReportSign(colors) }
    }
    return image.asAndroidBitmap()
}

private fun DrawScope.drawReportSign(colors: MapColors) {
    val sheet = sheetPath()
    drawPath(path = sheet, color = colors.tusz)
    drawPath(path = sheet, color = colors.papier, style = Stroke(width = OUTLINE, join = StrokeJoin.Round))
    drawPath(path = foldPath(), color = colors.papier)
    listOf(FIRST_LINE_Y, SECOND_LINE_Y).forEach { y ->
        drawLine(
            color = colors.papier,
            start = Offset(x = LINE_START, y = y),
            end = Offset(x = LINE_END, y = y),
            strokeWidth = LINE_STROKE,
            cap = StrokeCap.Round,
        )
    }
}

private fun sheetPath(): Path =
    Path().apply {
        moveTo(x = INSET, y = INSET)
        lineTo(x = SIGN_WIDTH - FOLD, y = INSET)
        lineTo(x = SIGN_WIDTH - INSET, y = FOLD)
        lineTo(x = SIGN_WIDTH - INSET, y = SHEET_BOTTOM)
        lineTo(x = TIP_X + TIP_HALF, y = SHEET_BOTTOM)
        lineTo(x = TIP_X, y = SIGN_HEIGHT - INSET)
        lineTo(x = TIP_X - TIP_HALF, y = SHEET_BOTTOM)
        lineTo(x = INSET, y = SHEET_BOTTOM)
        close()
    }

private fun foldPath(): Path =
    Path().apply {
        moveTo(x = SIGN_WIDTH - FOLD, y = INSET)
        lineTo(x = SIGN_WIDTH - FOLD, y = FOLD)
        lineTo(x = SIGN_WIDTH - INSET, y = FOLD)
        close()
    }
