/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.overlay.MapSheet
import io.github.dostepnykampus.feature.map.overlay.MapSheetHeader
import io.github.dostepnykampus.feature.map.overlay.SheetExits
import io.github.dostepnykampus.feature.map.overlay.asSentence

/**
 * Arkusz uwagi odcinka ścieżki dostosowanej na mapie V1: nagłówek „Uwaga na ścieżce” z „Zamknij”, treść uwagi
 * [remarks] jako zdanie, np. „Na ścieżkę wystaje krzak.”, i pod nią źródło danych. Arkusz nie ma czynności
 * zgłoszenia. Systemowe „Wstecz” wywołuje [SheetExits.onBack]. Otwiera go dotknięcie znaku „Uwaga na ścieżce”
 * albo czynność jego węzła TalkBack.
 *
 * Wymagania: US1.4, NFR-40, NFR-53
 *
 * @param remarks uwaga odcinka z danych PWr; nie może być pusta ani z samych spacji
 * @param exits „Zamknij” i „Wstecz”
 * @param modifier położenie arkusza na mapie
 * @param placement od dołu albo z boku mapy
 */
@Composable
internal fun PathRemarkSheet(
    remarks: String,
    exits: SheetExits,
    modifier: Modifier = Modifier,
    placement: SheetPlacement = SheetPlacement.Bottom,
) {
    val title = stringResource(R.string.mapa_uwaga_na_sciezce)
    PathSignSheet(title = title, exits = exits, modifier = modifier, placement = placement) {
        SheetSentence(remarks)
    }
}

/**
 * Arkusz pochylni na mapie V1: nagłówek „Pochylnia” z „Zamknij”, uwagi odcinków pochylni [ramp] jako zdania
 * w osobnych akapitach, a bez uwag „Dane PWr nie podają szczegółów tej pochylni.”, i pod nimi źródło danych.
 * Otwiera go dotknięcie pochylni albo czynność jej węzła TalkBack.
 *
 * Wymagania: US1.4, NFR-40, NFR-53
 *
 * @param ramp pochylnia z uwagami swoich odcinków
 * @param exits „Zamknij” i „Wstecz”
 * @param modifier położenie arkusza na mapie
 * @param placement od dołu albo z boku mapy
 */
@Composable
internal fun RampSheet(
    ramp: RampNote,
    exits: SheetExits,
    modifier: Modifier = Modifier,
    placement: SheetPlacement = SheetPlacement.Bottom,
) {
    val title = stringResource(R.string.mapa_pochylnia)
    PathSignSheet(title = title, exits = exits, modifier = modifier, placement = placement) {
        if (ramp.remarks.isEmpty()) SheetSentence(stringResource(R.string.mapa_pochylnia_bez_szczegolow))
        ramp.remarks.forEach { SheetSentence(it) }
    }
}

@Composable
private fun PathSignSheet(
    title: String,
    exits: SheetExits,
    modifier: Modifier = Modifier,
    placement: SheetPlacement = SheetPlacement.Bottom,
    content: @Composable () -> Unit,
) {
    BackHandler(onBack = exits.onBack)
    val header = @Composable { MapSheetHeader(title = title, onClose = exits.onClose, back = exits.back) }
    MapSheet(header = header, modifier = modifier, placement = placement) {
        content()
        Text(
            text = stringResource(R.string.mapa_uwaga_zrodlo),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SheetSentence(text: String) {
    Text(text = text.trim().asSentence(), style = MaterialTheme.typography.bodyLarge)
}
