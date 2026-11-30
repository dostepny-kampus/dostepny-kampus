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
 * Arkusz znaku uwag [remark] na mapie V1: nagłówek „Uwaga na ścieżce”, a przy pochylni „Uwaga przy pochylni”,
 * z „Zamknij”, każda uwaga osobnym akapitem jako zdanie, np. „Na ścieżkę wystaje krzak.”, i pod nimi źródło danych.
 * Arkusz nie ma czynności zgłoszenia. Systemowe „Wstecz” wywołuje [SheetExits.onBack]. Otwiera go dotknięcie znaku
 * albo czynność jego węzła TalkBack.
 *
 * Wymagania: US1.4, NFR-40, NFR-53
 *
 * @param remark znak uwag z danych PWr
 * @param exits „Zamknij” i „Wstecz”
 * @param modifier położenie arkusza na mapie
 * @param placement od dołu albo z boku mapy
 */
@Composable
internal fun PathRemarkSheet(
    remark: PathRemark,
    exits: SheetExits,
    modifier: Modifier = Modifier,
    placement: SheetPlacement = SheetPlacement.Bottom,
) {
    BackHandler(onBack = exits.onBack)
    MapSheet(modifier = modifier, placement = placement) {
        val title = stringResource(remark.titleRes())
        MapSheetHeader(title = title, onClose = exits.onClose, back = exits.back)
        remark.texts.forEach { Text(text = it.trim().asSentence(), style = MaterialTheme.typography.bodyLarge) }
        Text(
            text = stringResource(R.string.mapa_uwaga_zrodlo),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Nagłówek arkusza i podpis zaznaczenia znaku: „Uwaga przy pochylni” albo „Uwaga na ścieżce”. Wymagania: US1.4 */
internal fun PathRemark.titleRes(): Int =
    if (atRamp) R.string.mapa_uwaga_przy_pochylni else R.string.mapa_uwaga_na_sciezce
