/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.barrier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import io.github.dostepnykampus.core.designsystem.marking.BarrierPhoto
import io.github.dostepnykampus.core.designsystem.marking.SeverityLabel
import io.github.dostepnykampus.core.designsystem.marking.barrierPlace
import io.github.dostepnykampus.core.designsystem.marking.nameRes
import io.github.dostepnykampus.core.designsystem.time.campusDay
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.overlay.BuildingLink
import io.github.dostepnykampus.feature.map.overlay.MapSheet
import io.github.dostepnykampus.feature.map.overlay.SheetCloseButton
import io.github.dostepnykampus.feature.map.overlay.SheetExits

/**
 * Arkusz bariery na dole mapy V1 po dotknięciu znaku: plakietka uciążliwości ze znakiem i słowem,
 * obrysowany „Zamknij”, wiersz budynku, typ bariery tymi samymi napisami co na V2 jako nagłówek, miejsce
 * i „Sprawdzone 14.10.2026”. Wiersz budynku jest tylko dla bariery w budynku z katalogu: bariera poza
 * budynkiem nie ma budynku do pokazania (PW-5). Przy dużej czcionce arkusz się przewija.
 *
 * Miejsce składa [barrierPlace]. Dzień sprawdzenia liczy się w strefie czasu kampusu, nie telefonu.
 *
 * Wymagania: US1.5, US2.8, NFR-21, NFR-53, NFR-17, NFR-20
 *
 * @param chosen bariera z budynkiem i wejściem
 * @param exits „Zamknij” i wiersz budynku
 * @param modifier położenie arkusza na mapie
 * @param placement od dołu albo z boku mapy
 */
@Composable
internal fun BarrierSheet(
    chosen: ChosenBarrier,
    exits: SheetExits,
    modifier: Modifier = Modifier,
    placement: SheetPlacement = SheetPlacement.Bottom,
) {
    MapSheet(modifier = modifier, placement = placement) {
        SheetTop(chosen.barrier.severity, exits.onClose)
        chosen.building?.let { building ->
            BuildingLink(building.symbol, onClick = { exits.onBuilding(building.symbol) })
        }
        BarrierFacts(chosen)
    }
}

@Composable
private fun SheetTop(severity: Severity, onClose: () -> Unit) {
    val isLarge = currentLayoutFit().isLargeText
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        if (isLarge) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                SheetCloseButton(onClose)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SeverityLabel(severity)
            Spacer(Modifier.weight(1f))
            if (!isLarge) SheetCloseButton(onClose)
        }
    }
}

/**
 * Typ bariery jako nagłówek krojem [titleStyle], miejsce z [barrierPlace], gdy [hasPlace], „Na ścieżce dostosowanej.”
 * przy barierze na odcinku ścieżki, „Sprawdzone 14.10.2026” i zdjęcie z [BarrierPhoto].
 *
 * Wymagania: US1.5, US2.2, BR-17, NFR-21, US1.4, NFR-19
 */
@Composable
internal fun BarrierFacts(
    chosen: ChosenBarrier,
    hasPlace: Boolean = true,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    val barrier = chosen.barrier
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        Text(
            text = stringResource(barrier.type?.nameRes() ?: R.string.mapa_bariera_bez_typu),
            modifier = Modifier.semantics { heading() },
            style = titleStyle,
            fontWeight = Typografia.wyroznienieWaga,
        )
        if (hasPlace) BarrierPlace(chosen)
        if (chosen.isOnPath) {
            Text(text = stringResource(R.string.mapa_bariera_na_sciezce), style = MaterialTheme.typography.bodyLarge)
        }
        barrier.verifiedAt?.let { verified ->
            val day = campusDay(verified)
            Text(
                text = stringResource(R.string.mapa_bariera_sprawdzone, day),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BarrierPhoto(url = barrier.photoUrl, type = barrier.type)
    }
}

@Composable
private fun BarrierPlace(chosen: ChosenBarrier) {
    Text(
        text =
            barrierPlace(
                symbol = chosen.barrier.buildingSymbol,
                name = chosen.building?.name,
                entrance = chosen.entrance,
                floor = chosen.barrier.floor,
            ),
        style = MaterialTheme.typography.bodyLarge,
    )
}
