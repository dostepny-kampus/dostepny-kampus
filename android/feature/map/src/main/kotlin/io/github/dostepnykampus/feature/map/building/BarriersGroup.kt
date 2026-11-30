/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton
import io.github.dostepnykampus.core.designsystem.bar.PinnedButtonKind
import io.github.dostepnykampus.core.designsystem.card.GroupContainer
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.card.itemActionName
import io.github.dostepnykampus.core.designsystem.card.spokenName
import io.github.dostepnykampus.core.designsystem.marking.SeverityLabel
import io.github.dostepnykampus.core.designsystem.marking.nameRes
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.barrier.BarrierFacts
import io.github.dostepnykampus.feature.map.barrier.ChosenBarrier

/**
 * Grupa „Bariery w budynku” na karcie: każde zgłoszenie przyjęte budynku z uciążliwością, typem, miejscem, dniem
 * sprawdzenia, w tych samych słowach co arkusz bariery na mapie. Gdy dane są, a budynek nie ma zgłoszeń przyjętych,
 * grupa jest w stanie pustym z przyciskiem „Zgłoś barierę”; bez danych o barierach grupy nie ma. TalkBack czyta
 * czynności przy barierze z jej typem, np. „Popraw zgłoszenie: Schody”.
 *
 * Wymagania: US2.2, US2.3, US2.4, US2.5, US2.7, BR-17, NFR-21, US8.4, BR-3, BR-18, NFR-18
 *
 * @param card karta budynku; `null` w [BuildingCardUiState.Ready.barriers] oznacza brak grupy
 * @param onReport „Zgłoś barierę” w stanie pustym: zgłoszenie szybkie V4 z karty tego budynku
 * @param onReportRemoval „Zgłoś, że bariery nie ma” dla identyfikatora zgłoszenia; `null` ukrywa przycisk
 * @param onReplaceBarrier „Popraw zgłoszenie” przy własnym zgłoszeniu przyjętym i przy przyjętym zgłoszeniu szybkim;
 *   `null` ukrywa przycisk
 */
@Composable
internal fun BarriersGroup(
    card: BuildingCardUiState.Ready,
    onReport: () -> Unit,
    onReportRemoval: ((String) -> Unit)?,
    onReplaceBarrier: ((String) -> Unit)? = null,
) {
    val barriers = card.barriers ?: return
    if (barriers.isEmpty()) {
        EmptyBarriers(onReport)
        return
    }
    val entranceNames = card.entrances.associate { it.entrance.id to it.entrance.name }
    GroupContainer(title = stringResource(R.string.karta_bariery)) {
        Column(verticalArrangement = Arrangement.spacedBy(Odstepy.m)) {
            barriers.forEach { barrier ->
                Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
                    val title = stringResource(barrier.type?.nameRes() ?: R.string.mapa_bariera_bez_typu)
                    SeverityLabel(barrier.severity)
                    BarrierFacts(ChosenBarrier(barrier, building = null, entrance = entranceNames[barrier.entranceId]))
                    if (onReplaceBarrier != null && (barrier.isQuick || barrier.id in card.ownBarrierIds)) {
                        val text = stringResource(R.string.karta_popraw_zgloszenie)
                        PinnedButton(
                            text = text,
                            onClick = { onReplaceBarrier(barrier.id) },
                            modifier = Modifier.fillMaxWidth().spokenName(itemActionName(action = text, item = title)),
                            kind = PinnedButtonKind.Outlined,
                        )
                    }
                    onReportRemoval?.let { report ->
                        val text = stringResource(R.string.karta_bariera_usunieta)
                        PinnedButton(
                            text = text,
                            onClick = { report(barrier.id) },
                            modifier = Modifier.fillMaxWidth().spokenName(itemActionName(action = text, item = title)),
                            kind = PinnedButtonKind.Outlined,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyBarriers(onReport: () -> Unit) {
    GroupContainer(title = stringResource(R.string.karta_bariery)) {
        Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
            Text(
                text = stringResource(R.string.karta_bariery_brak),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.karta_bariery_brak_opis),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedAction(onClick = onReport, modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.przycisk)) {
                Text(text = stringResource(R.string.karta_bariery_zglos), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
