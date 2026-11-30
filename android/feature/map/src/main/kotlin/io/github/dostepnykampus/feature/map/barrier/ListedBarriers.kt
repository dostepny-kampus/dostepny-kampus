/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.barrier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.feature.map.R

/**
 * Bariery ze zgłoszeń przyjętych z serwera albo z kopii w telefonie.
 *
 * Wymagania: US2.5, US2.7, NFR-10
 *
 * @property barriers bariery; pusta lista to brak zgłoszeń przyjętych
 */
@Immutable
data class KnownBarriers(val barriers: List<AcceptedBarrier>)

/**
 * Bariery budynku na karcie listy budynków.
 *
 * Wymagania: US2.5, US2.7, NFR-19
 *
 * @property barriers zgłoszenia przyjęte budynku z nazwami wejść; pusta lista to brak zgłoszeń przyjętych
 */
@Immutable
internal data class ListedBarriers(val barriers: List<ChosenBarrier>)

/**
 * Wiersze [BarrierLine] z miejscem w budynku dla każdej bariery z [listed], a bez barier „Brak zgłoszonych barier”.
 *
 * Wymagania: US2.5, NFR-21
 */
@Composable
internal fun ListedBarrierLines(listed: ListedBarriers) {
    if (listed.barriers.isEmpty()) {
        Text(
            text = stringResource(R.string.karta_bariery_brak),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.xs)) {
        listed.barriers.forEach { chosen -> key(chosen.barrier.id) { BarrierLine(chosen, hasPlace = true) } }
    }
}

/**
 * Tekst [ListedBarrierLines] dla TalkBack: wiersze barier po przecinku albo „Brak zgłoszonych barier”.
 *
 * Wymagania: US2.5, NFR-18
 */
@Composable
@ReadOnlyComposable
internal fun listedBarriersText(listed: ListedBarriers): String =
    if (listed.barriers.isEmpty()) {
        stringResource(R.string.karta_bariery_brak)
    } else {
        listed.barriers.map { barrierLineText(it, hasPlace = true) }.joinToString(separator = ", ")
    }
