/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.location

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.core.geo.allRings
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.PanDirection
import io.github.dostepnykampus.core.map.camera.mercatorY
import io.github.dostepnykampus.core.map.camera.moved
import io.github.dostepnykampus.core.map.camera.zoomedIn
import io.github.dostepnykampus.core.map.camera.zoomedOut
import io.github.dostepnykampus.core.map.overlay.MapControlIcons
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.feature.capture.R
import kotlin.math.PI
import kotlin.math.pow

private const val MAIN_BUILDING = "A-1"
private const val WORLD_DP_AT_ZOOM_0 = 512.0
private const val FULL_TURN_DEGREES = 360.0
private val MARK_OUTER_RADIUS = 14.dp
private val MARK_INNER_RADIUS = 9.dp
private val OUTLINE_WIDTH = 1.5.dp
private val PWR_CENTER = GeoPoint(longitude = 17.0603, latitude = 51.1079)

internal data class PickerControl(
    @StringRes val name: Int,
    val icon: ImageVector,
    val move: (MapCamera) -> MapCamera,
)

/**
 * Budynki katalogu dla mapy wyboru miejsca.
 *
 * @property items budynki z konturami
 */
@Immutable
data class PickerBuildings(val items: List<Building>)

internal val PICKER_CONTROLS =
    listOf(
        PickerControl(R.string.wybor_miejsca_w_lewo, ChevronIcons.Left) { it.moved(PanDirection.LEFT) },
        PickerControl(R.string.wybor_miejsca_w_gore, ChevronIcons.Up) { it.moved(PanDirection.UP) },
        PickerControl(R.string.wybor_miejsca_w_dol, ChevronIcons.Down) { it.moved(PanDirection.DOWN) },
        PickerControl(R.string.wybor_miejsca_w_prawo, ChevronIcons.Right) { it.moved(PanDirection.RIGHT) },
        PickerControl(R.string.wybor_miejsca_powieksz, MapControlIcons.Plus) { it.zoomedIn() },
        PickerControl(R.string.wybor_miejsca_pomniejsz, MapControlIcons.Minus) { it.zoomedOut() },
    )

/** Środek budynku głównego albo pierwszego z [buildings]; środek kampusu bez budynków. */
internal fun startPoint(buildings: List<Building>): GeoPoint {
    val start = buildings.firstOrNull { it.symbol == MAIN_BUILDING } ?: buildings.firstOrNull() ?: return PWR_CENTER
    val points = start.outline.allRings().flatten()
    return GeoPoint(
        longitude = (points.minOf { it.longitude } + points.maxOf { it.longitude }) / 2,
        latitude = (points.minOf { it.latitude } + points.maxOf { it.latitude }) / 2,
    )
}

/**
 * Kontury [buildings] w rzucie Merkatora widoku [camera] i znacznik w środku. Przeciągnięcie oddaje przesunięcie
 * mapy w dp przez [onPan]: na wschód i na północ.
 */
@Composable
internal fun PlaceCanvas(buildings: PickerBuildings, camera: MapCamera, onPan: (east: Float, north: Float) -> Unit) {
    val colors = DostepnyKampusTheme.mapColors
    val mark = MaterialTheme.colorScheme
    val description = stringResource(R.string.wybor_miejsca_mapa)
    val pan by rememberUpdatedState(onPan)
    Canvas(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.lad)
                .semantics { contentDescription = description }
                .pointerInput(Unit) {
                    detectDragGestures { _, drag -> pan(drag.x / density, drag.y / density) }
                },
    ) {
        buildings.items.forEach { building ->
            val outline = ringsPath(building.outline.allRings(), camera)
            drawPath(path = outline, color = colors.pwr)
            drawPath(path = outline, color = colors.pwrKontur, style = Stroke(width = OUTLINE_WIDTH.toPx()))
        }
        drawCircle(color = mark.surface, radius = MARK_OUTER_RADIUS.toPx())
        drawCircle(color = mark.primary, radius = MARK_INNER_RADIUS.toPx())
        drawCircle(color = Color.White, radius = OUTLINE_WIDTH.toPx())
    }
}

private fun DrawScope.ringsPath(rings: List<List<GeoPoint>>, camera: MapCamera): Path =
    Path().apply {
        fillType = PathFillType.EvenOdd
        rings.forEach { ring ->
            ring.forEachIndexed { index, point ->
                val at = offsetOf(point, camera)
                if (index == 0) moveTo(x = at.x, y = at.y) else lineTo(x = at.x, y = at.y)
            }
            close()
        }
    }

private fun DrawScope.offsetOf(point: GeoPoint, camera: MapCamera): Offset {
    val worldPx = WORLD_DP_AT_ZOOM_0 * 2.0.pow(camera.zoom) * density
    val east = (point.longitude - camera.center.longitude) / FULL_TURN_DEGREES * worldPx
    val south = (mercatorY(camera.center.latitude) - mercatorY(point.latitude)) / (2 * PI) * worldPx
    return Offset(x = center.x + east.toFloat(), y = center.y + south.toFloat())
}
