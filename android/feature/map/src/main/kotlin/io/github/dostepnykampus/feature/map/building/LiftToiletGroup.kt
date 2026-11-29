/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.GroupContainer
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.feature.map.R
import kotlinx.coroutines.launch

/**
 * Grupa „Winda i toaleta” z faktów o piętrach [facts]; bez windy i toalety dostosowanej w planach grupy nie ma.
 *
 * Wymagania: US16.3, US2.3, NFR-40
 */
@Composable
internal fun LiftToiletGroup(facts: FloorFacts, modifier: Modifier = Modifier) {
    if (facts.elevator == null && facts.toilet == null) return
    val words =
        PresenceWords(
            onFloors = stringResource(R.string.karta_na_pietrach),
            everywhere = stringResource(R.string.karta_kazde_pietro),
            missing = stringResource(R.string.karta_nie_ma_na_pietrach),
            and = stringResource(R.string.karta_i),
        )
    GroupContainer(title = stringResource(R.string.karta_winda_toaleta), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Odstepy.m)) {
            facts.elevator?.let { lift ->
                FactRow(title = stringResource(R.string.karta_winda), text = presenceText(lift, words))
            }
            facts.toilet?.let { toilet ->
                val text = "${stringResource(R.string.karta_toaleta_dla)} ${presenceText(toilet, words)}"
                FactRow(title = stringResource(R.string.karta_toaleta), text = text)
            }
        }
    }
}

@Composable
private fun FactRow(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.xs)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * Skrót faktów potwierdzonych danymi: chipy „Winda” i „Toaleta dostosowana” z faktów o piętrach [facts]. Chip stoi
 * tylko przy fakcie z danych; bez żadnego faktu skrótu nie ma. Dotknięcie chipu przewija do grupy z [target].
 *
 * Wymagania: US2.3, US2.8, NFR-17
 */
@Composable
internal fun FactsShortcut(facts: FloorFacts?, target: BringIntoViewRequester) {
    if (facts == null || (facts.elevator == null && facts.toilet == null)) return
    val scope = rememberCoroutineScope()
    val show: () -> Unit = { scope.launch { target.bringIntoView() } }
    FlowRow(
        modifier = Modifier.padding(top = Odstepy.s),
        horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
    ) {
        if (facts.elevator != null) AssistChip(onClick = show, label = { Text(stringResource(R.string.karta_winda)) })
        if (facts.toilet != null) AssistChip(onClick = show, label = { Text(stringResource(R.string.karta_toaleta)) })
    }
}
