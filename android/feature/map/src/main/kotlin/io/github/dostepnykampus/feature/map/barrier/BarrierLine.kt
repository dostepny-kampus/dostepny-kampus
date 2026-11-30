/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.barrier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.marking.SeverityIcon
import io.github.dostepnykampus.core.designsystem.marking.barrierPlaceInside
import io.github.dostepnykampus.core.designsystem.marking.nameRes
import io.github.dostepnykampus.feature.map.R

/**
 * Wiersz bariery: znak i pogrubione słowo uciążliwości, po dwukropku typ bariery, a gdy [hasPlace], w nawiasie miejsce
 * w budynku, np. „Blokada: schody przy wejściu (Wejście Cesarskie, parter)”.
 *
 * Wymagania: US2.2, US2.5, BR-25
 *
 * @param chosen bariera z nazwą wejścia
 * @param hasPlace czy dopisać wejście i piętro z [chosen]
 */
@Composable
internal fun BarrierLine(chosen: ChosenBarrier, hasPlace: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SeverityIcon(chosen.barrier.severity)
        val severity = stringResource(chosen.barrier.severity.nameRes())
        val text = barrierLineText(chosen, hasPlace)
        val word = if (text.startsWith("$severity:")) severity.length + 1 else severity.length
        Text(
            text =
                buildAnnotatedString {
                    append(text)
                    addStyle(SpanStyle(fontWeight = Typografia.wyroznienieWaga), start = 0, end = word)
                },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/**
 * Tekst wiersza [BarrierLine] bez znaku, także do opisu dla TalkBack.
 *
 * Wymagania: US2.2, US2.5, NFR-18
 *
 * @param chosen bariera z nazwą wejścia
 * @param hasPlace czy dopisać wejście i piętro z [chosen]
 */
@Composable
@ReadOnlyComposable
internal fun barrierLineText(chosen: ChosenBarrier, hasPlace: Boolean): String {
    val barrier = chosen.barrier
    val severity = stringResource(barrier.severity.nameRes())
    val type = barrier.type?.run { stringResource(nameRes()).replaceFirstChar(Char::lowercaseChar) }
    val kind = type?.let { stringResource(R.string.mapa_bariera_typ, severity, it) } ?: severity
    val place = if (hasPlace) barrierPlaceInside(entrance = chosen.entrance, floor = barrier.floor) else null
    return place?.let { stringResource(R.string.mapa_bariera_z_miejscem, kind, it) } ?: kind
}
