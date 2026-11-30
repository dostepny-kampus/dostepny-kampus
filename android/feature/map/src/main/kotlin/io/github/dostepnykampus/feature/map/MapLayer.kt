/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.dostepnykampus.feature.map.barrier.BarrierDescriptions
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.ShownPlan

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
internal fun BarrierNodes(barriers: ShownBarriers, plan: ShownPlan?, signs: SignSheetState) {
    BarrierDescriptions(
        barriers = barriers,
        planBuilding = plan?.building,
        selected = signs.barrierId,
        onOpen = { signs.open(sign = TouchSign.BARRIER, id = it) },
    )
}
