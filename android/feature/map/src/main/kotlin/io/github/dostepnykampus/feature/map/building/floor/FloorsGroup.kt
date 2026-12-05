/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building.floor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.card.GroupContainer
import io.github.dostepnykampus.core.designsystem.card.GroupFrame
import io.github.dostepnykampus.core.designsystem.card.GroupItemDivider
import io.github.dostepnykampus.core.designsystem.card.TextAction
import io.github.dostepnykampus.core.designsystem.expand.expandStateDescription
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.feature.map.R

/**
 * Opis piętra z funkcji [functions]: od najczęstszej, z liczbą w nawiasie przy kilku, kolejne od małej litery,
 * np. „Sala (2), portiernia.”.
 *
 * Wymagania: US16.3, NFR-19
 */
internal fun floorDescriptionText(functions: List<Counted>): String =
    functions
        .mapIndexed { index, function ->
            val name = if (index == 0) function.name else function.name.replaceFirstChar { it.lowercase() }
            if (function.count > 1) "$name (${function.count})" else name
        }.joinToString(postfix = ".")

/**
 * Grupa „Piętra” z faktów [facts]: piętra od najniższego, opis piętra rozwijany etykietą, na start zwinięty;
 * piętro bez opisu, bez znaków planu i bez sal z numerem ma samą etykietę. Rozwinięte piętro ma pod opisem część
 * „Na tym piętrze” z wierszem każdego znaku planu; wiersz daje [onShowSign] identyfikator piętra i pomieszczenia
 * znaku. Pod nią stoją „Sale piętra” ([FloorRooms]); numer daje [onShowRoom] identyfikator piętra i salę. Pod
 * etykietą „Pokaż na planie” daje [onShowPlan] identyfikator piętra. Bez faktów o piętrach grupa ma napis o braku
 * planu, gdy budynek jest podstawowy ([isBasic]), a inaczej napis, że plan sprawdzimy po połączeniu z internetem.
 *
 * Wymagania: US16.3, US16.2, US16.1, US4.6, US18.1, NFR-10, NFR-17, NFR-18, NFR-19
 */
@Composable
internal fun FloorsGroup(
    facts: FloorFacts?,
    isBasic: Boolean,
    onShowPlan: (String) -> Unit = {},
    onShowSign: (String, String) -> Unit = { _, _ -> },
    onShowRoom: (String, FloorRoom) -> Unit = { _, _ -> },
) {
    GroupContainer(title = stringResource(R.string.karta_pietra)) {
        if (facts == null) {
            val text = if (isBasic) R.string.karta_bez_planu else R.string.karta_plan_nieznany
            Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge)
        } else {
            facts.floors.forEachIndexed { index, described ->
                if (index > 0) HorizontalDivider()
                FloorRow(
                    described = described,
                    onShowPlan = { onShowPlan(described.floor.id) },
                    onShowSign = { onShowSign(described.floor.id, it) },
                    onShowRoom = { onShowRoom(described.floor.id, it) },
                )
            }
        }
    }
}

@Composable
private fun FloorRow(
    described: FloorDescription,
    onShowPlan: () -> Unit,
    onShowSign: (String) -> Unit,
    onShowRoom: (FloorRoom) -> Unit,
) {
    val label = described.floor.label
    var isExpanded by rememberSaveable(described.floor.id) { mutableStateOf(false) }
    val isExpandable = described.functions.isNotEmpty() || described.signs.isNotEmpty() || described.rooms.isNotEmpty()
    Column {
        FloorHeader(label = label, isExpanded = isExpanded.takeIf { isExpandable }) { isExpanded = !isExpanded }
        if (isExpanded) FloorDetails(described = described, onShowSign = onShowSign, onShowRoom = onShowRoom)
        val action = stringResource(R.string.karta_pokaz_na_planie_czytaj, label)
        TextAction(onClick = onShowPlan, modifier = Modifier.semantics { contentDescription = action }) {
            Text(stringResource(R.string.karta_pokaz_na_planie))
        }
    }
}

@Composable
private fun FloorHeader(label: String, isExpanded: Boolean?, onToggle: () -> Unit) {
    val header = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.minimum)
    val state = expandStateDescription(isExpanded == true)
    Row(
        modifier =
            if (isExpanded != null) {
                header
                    .focusRing(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { stateDescription = state }
            } else {
                header
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (isExpanded != null) {
            Icon(if (isExpanded) ChevronIcons.Up else ChevronIcons.Down, contentDescription = null)
        }
    }
}

@Composable
private fun FloorDetails(described: FloorDescription, onShowSign: (String) -> Unit, onShowRoom: (FloorRoom) -> Unit) {
    if (described.functions.isNotEmpty()) {
        Text(text = floorDescriptionText(described.functions), style = MaterialTheme.typography.bodyLarge)
    }
    if (described.signs.isNotEmpty()) FloorSigns(described = described, onShowSign = onShowSign)
    if (described.rooms.isNotEmpty()) FloorRooms(described = described, onShowRoom = onShowRoom)
}

@Composable
private fun FloorSigns(described: FloorDescription, onShowSign: (String) -> Unit) {
    Column(modifier = Modifier.padding(top = Odstepy.s + Odstepy.xs)) {
        Text(
            text = stringResource(R.string.karta_na_tym_pietrze),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        GroupFrame(modifier = Modifier.padding(top = Odstepy.s)) {
            described.signs.forEachIndexed { index, sign ->
                if (index > 0) GroupItemDivider()
                FloorSignRow(sign = sign, onClick = { onShowSign(sign.room) })
            }
        }
    }
}

@Composable
private fun FloorSignRow(sign: FloorSign, onClick: () -> Unit) {
    val action = stringResource(R.string.karta_pokaz_na_planie)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = CeleDotyku.minimum)
                .focusRing(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                .clickable(onClickLabel = action, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(sign.title),
                fontWeight = Typografia.wyroznienieWaga,
                style = MaterialTheme.typography.titleMedium,
            )
            listOfNotNull(landmarkText(sign.landmark), liftText(sign.lift)).forEach { line ->
                Text(
                    text = line,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Icon(imageVector = ChevronIcons.Right, contentDescription = null)
    }
}

@Composable
@ReadOnlyComposable
private fun landmarkText(landmark: SignLandmark?): String? =
    when (landmark) {
        is SignLandmark.NumberedRoom -> stringResource(R.string.karta_znak_przy_sali, landmark.number)
        is SignLandmark.NamedEntrance -> stringResource(R.string.karta_znak_najblizej, landmark.name)
        null -> null
    }

@Composable
@ReadOnlyComposable
private fun liftText(lift: LiftStops?): String? {
    val floors = lift?.floors.orEmpty()
    if (floors.isEmpty()) return null
    val isRange = lift?.isEveryFloor == true && floors.size > 1
    val stops =
        if (isRange) {
            stringResource(R.string.karta_pietra_od_do, floors.first(), floors.last())
        } else {
            floors
                .mapIndexed { index, floor -> if (index == 0) floor else floor.replaceFirstChar { it.lowercase() } }
                .joinToString()
        }
    return stringResource(R.string.mapa_winda_jedzie, stops)
}
