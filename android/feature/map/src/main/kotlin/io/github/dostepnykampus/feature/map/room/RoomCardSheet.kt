/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.room

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.bar.BackHeader
import io.github.dostepnykampus.core.designsystem.card.PrimaryAction
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.overlay.BuildingLink
import io.github.dostepnykampus.feature.map.overlay.MapSheet
import io.github.dostepnykampus.feature.map.overlay.MapSheetHeader

/**
 * Karta [room] z drogą tekstem i powrotem do planu [onShowMap], pokazana sposobem [placement]: z [onShowMap] na cały
 * ekran, bez niego od dołu albo z boku mapy.
 *
 * Wymagania: US18.1, US18.2, US18.3, NFR-22
 */
@Composable
internal fun RoomCardSheet(
    room: OpenRoom,
    onBuilding: (String) -> Unit,
    modifier: Modifier = Modifier,
    onShowMap: (() -> Unit)? = null,
    onDetails: ((RoomStepDetail) -> Unit)? = null,
    placement: SheetPlacement = if (onShowMap != null) SheetPlacement.Full else SheetPlacement.Bottom,
) {
    val (card, onClose, onStep) = room
    val found = card.found
    val title = stringResource(R.string.mapa_sala, found.room.number.orEmpty())
    val header =
        @Composable {
            if (onShowMap == null) {
                MapSheetHeader(title = title, onClose = onClose)
            } else {
                BackHeader(title = title, onBack = onClose, horizontalPadding = 0.dp)
            }
        }
    MapSheet(header = header, modifier = modifier, placement = placement) {
        if (card.isStepByStep && onShowMap == null) {
            RoomStepByStep(room = room, onDetails = onDetails)
        } else {
            Text(text = found.roomDetail(), style = MaterialTheme.typography.bodyLarge)
            BuildingLink(symbol = found.building, onClick = { onBuilding(found.building) })
            val pick = onStep.takeIf { onShowMap == null }
            RoomWayHeader(card = card, onStart = pick?.let { { room.onStepByStep(true) } })
            RoomWayContent(card = card, onStep = pick, onDetails = onDetails)
        }
        if (onShowMap != null) {
            PrimaryAction(onClick = onShowMap, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.mapa_sala_pokaz_na_mapie), textAlign = TextAlign.Center)
            }
        }
    }
}
