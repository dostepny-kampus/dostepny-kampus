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
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.dostepnykampus.feature.map.barrier.BarrierDescriptions
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.path.PathRemarkDescriptions
import io.github.dostepnykampus.feature.map.path.PathSigns
import io.github.dostepnykampus.feature.map.path.RampDescriptions
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.room.RoomScene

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
