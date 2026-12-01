/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.barrier.BarrierDescriptions
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.campus.barrierOffsetDp
import io.github.dostepnykampus.feature.map.campus.isUnknownOnPlan
import io.github.dostepnykampus.feature.map.campus.outlineOf
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.path.PathRemarkDescriptions
import io.github.dostepnykampus.feature.map.path.PathSigns
import io.github.dostepnykampus.feature.map.path.RampDescriptions
import io.github.dostepnykampus.feature.map.path.ramp
import io.github.dostepnykampus.feature.map.path.remark
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.room.RoomScene
import io.github.dostepnykampus.feature.map.room.SignReveal
import io.github.dostepnykampus.feature.map.style.CAPTION_OFFSET_DP
import io.github.dostepnykampus.feature.map.style.MARKS_MIN_ZOOM
import io.github.dostepnykampus.feature.map.style.PLAN_CAPTION_OFFSET_DP
import io.github.dostepnykampus.feature.map.style.REMARK_CAPTION_OFFSET_DP
import io.github.dostepnykampus.feature.map.style.barrierCaptionGap

private const val CAPTION_MAX_FONT_SCALE = 1.4f
private const val CAPTION_HEIGHT_FACTOR = 1.8

/**
 * Co zasłania mapę V1 w całości: karta sali na całym ekranie ([isRoomFull]) albo lista budynków ([isUnderList]).
 * Pod listą mapa zostaje gotowa do wyboru, ale niewidoczna, poza czytnikiem ekranu i poza fokusem klawiatury,
 * więc po wyborze z listy kontur budynku stoi razem z kartą zamiast po wczytaniu mapy od zera.
 *
 * Wymagania: US2.5, US18.1, NFR-19
 */
internal class MapHidden(val isRoomFull: Boolean, val isUnderList: Boolean) {
    /** Czy otwarta sala [room] ma kartę nad mapą, a nie na całym ekranie. */
    fun isRoomOnMap(room: OpenRoom?): Boolean = room != null && !isRoomFull

    /** Sala [room] dla kamery mapy: karta nad mapą albo na całym ekranie, z planem [plan] i znakiem planu [sign]. */
    fun room(room: OpenRoom?, plan: ShownPlan?, sign: String?): RoomScene =
        RoomScene(room = room, isOnMap = isRoomOnMap(room), plan = plan, sign = sign)
}

/**
 * Warstwa mapy poza drzewem TalkBack, gdy [isCovered]: mapę zakrywa nakładka na cały ekran albo lista budynków.
 * Nakładki są sąsiadami tej warstwy, więc ich treść zostaje dostępna.
 *
 * Wymagania: NFR-18
 */
internal fun Modifier.coveredFor(isCovered: Boolean): Modifier = if (isCovered) clearAndSetSemantics {} else this

/**
 * Bariery widoczne na mapie jako węzły TalkBack; dotknięcie otwiera arkusz bariery.
 *
 * Wymagania: NFR-18
 */
@Composable
internal fun BoxScope.BarrierNodes(barriers: ShownBarriers, plan: ShownPlan?, signs: SignSheetState) {
    BarrierDescriptions(
        barriers = barriers,
        modifier = Modifier.align(Alignment.Center),
        planBuilding = plan?.building,
        selected = signs.barrierId,
        onOpen = { signs.open(sign = TouchSign.BARRIER, id = it) },
    )
}

/**
 * Znaki „Uwaga na ścieżce” i pochylnie z [paths] jako węzły TalkBack; czynność węzła otwiera arkusz znaku.
 *
 * Wymagania: US1.4, NFR-18
 */
@Composable
internal fun PathSignNodes(paths: PathSigns, signs: SignSheetState) {
    PathRemarkDescriptions(
        signs = paths,
        selected = signs.remarkId,
        onOpen = { signs.open(sign = TouchSign.REMARK, id = it) },
    )
    RampDescriptions(
        signs = paths,
        selected = signs.rampId,
        onOpen = { signs.open(sign = TouchSign.RAMP, id = it) },
    )
}

/**
 * Znak z pinezką z [ScreenSheet.signs] przy danych [ui], barierach [barriers] i planie [plan] do odsłonięcia
 * nad arkuszem od dołu; `null` bez arkusza, dla karty sali lub przy zaznaczonym wejściu z karty V2.
 *
 * Wymagania: US1.5, US2.1, US16.1, US1.4, NFR-56
 */
@Composable
internal fun ScreenSheet.rememberSignReveal(
    ui: CampusMapUiState,
    barriers: ShownBarriers,
    plan: ShownPlan?,
): SignReveal? {
    val active = signs.chosen
    val scale = LocalDensity.current.fontScale.coerceAtMost(CAPTION_MAX_FONT_SCALE)
    val captionDp = Typografia.napisyMapy.value * scale * CAPTION_HEIGHT_FACTOR
    val focus = layout.focus
    val isMarked = active?.sign == TouchSign.ENTRANCE && (focus as? MapFocus.Entrance)?.id == active.id
    if (active == null || isMarked) return null
    val base =
        if (active.sign == TouchSign.BARRIER) {
            barrierReveal(id = active.id, focus = focus, data = ui.mapData, barriers = barriers, plan = plan)
        } else {
            signWithGap(chosen = active, ui = ui, plan = plan)
        }
    return base?.copy(key = active, belowDp = base.belowDp + captionDp)
}

private fun signWithGap(chosen: ChosenSign, ui: CampusMapUiState, plan: ShownPlan?): SignReveal? {
    val gap =
        when (chosen.sign) {
            TouchSign.ENTRANCE -> CAPTION_OFFSET_DP
            TouchSign.PLAN -> PLAN_CAPTION_OFFSET_DP
            TouchSign.REMARK, TouchSign.RAMP -> REMARK_CAPTION_OFFSET_DP
            TouchSign.BARRIER, TouchSign.ROOM_STEP, TouchSign.ROOM -> null
        }
    val point = signPoint(chosen = chosen, ui = ui, plan = plan)
    return if (gap != null && point != null) SignReveal(key = chosen, point = point, belowDp = gap) else null
}

private fun barrierReveal(
    id: String,
    focus: MapFocus?,
    data: CampusMapData?,
    barriers: ShownBarriers,
    plan: ShownPlan?,
): SignReveal? {
    val barrier = barriers.barriers.firstOrNull { it.id == id } ?: return null
    val sym = barrier.buildingSymbol
    val isUnknown = plan != null && plan.building == sym && barrier.floor.isUnknownOnPlan
    val beside = barrier.entranceId?.let { data?.barrierOffsetDp(entranceId = it, buildingSymbol = sym) }
    val alone = data?.outlineOf((focus as? MapFocus.Building)?.takeIf { it.floor == null }?.symbol)
    val minZoom =
        when {
            alone == null -> MARKS_MIN_ZOOM
            sym in alone -> 0.0
            else -> Double.POSITIVE_INFINITY
        }
    return SignReveal(
        key = id,
        point = barrier.location,
        belowDp = barrierCaptionGap(isUnknownOnPlan = isUnknown),
        besideOffset = beside,
        besideMinZoom = minZoom,
    )
}

private fun signPoint(chosen: ChosenSign, ui: CampusMapUiState, plan: ShownPlan?): GeoPoint? {
    val entrances = ui.catalog?.entrances.orEmpty()
    val rooms = plan?.run { rooms[floor]?.rooms }.orEmpty()
    return when (chosen.sign) {
        TouchSign.ENTRANCE -> entrances.firstOrNull { it.id == chosen.id }?.location
        TouchSign.PLAN -> rooms.firstOrNull { it.id == chosen.id }?.labelPoint
        TouchSign.REMARK -> ui.pathSigns.remark(chosen.id)?.location
        TouchSign.RAMP -> ui.pathSigns.ramp(chosen.id)?.location
        TouchSign.BARRIER, TouchSign.ROOM_STEP, TouchSign.ROOM -> null
    }
}
