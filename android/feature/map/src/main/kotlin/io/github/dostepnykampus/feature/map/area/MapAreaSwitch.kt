/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.area

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.core.map.overlay.MapControlIcons
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.overlay.MapTogglePill

/**
 * Przycisk terenu mapy V1 według makiety hi-fi: znak „⊙”, nazwa pokazanego terenu i znak rozwinięcia, a pod nim,
 * gdy [isOpen], panel „Teren na mapie” z listą terenów. Przycisk ma cel dotyku 48 dp i nazwę dla
 * TalkBack „Teren: Kampus główny. Zmień teren”. Po otwarciu panelu fokus stoi na nagłówku, a po
 * zamknięciu wraca na przycisk, dlatego przycisk przyjmuje fokus także w trybie dotyku; „Wstecz” zamyka
 * panel.
 *
 * Wymagania: US1.6, US1.7, NFR-17, NFR-18, NFR-20
 *
 * @param areas lista terenów; pusta nie pokazuje przycisku
 * @param isOpen czy panel jest otwarty
 * @param onOpenChange dotknięcie przycisku, „Zamknij” w panelu albo „Wstecz”
 * @param onChoose nazwa terenu wybranego na liście
 * @param modifier położenie na mapie
 * @param hasPanel czy otwarty panel stoi pod przyciskiem; bez tego stoi w miejscu arkusza poza przyciskiem
 * @param isRaised czy przycisk stoi nad mapą z cieniem; w nagłówku niskiego okna jest obrysowany jak pole, bez cienia
 */
@Composable
internal fun MapAreaSwitch(
    areas: AreaList,
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onChoose: (String) -> Unit,
    modifier: Modifier = Modifier,
    hasPanel: Boolean = true,
    isRaised: Boolean = true,
) {
    val shown = areas.choices.firstOrNull() ?: return
    val button = remember { FocusRequester() }
    var hasBeenOpen by remember { mutableStateOf(isOpen) }
    LaunchedEffect(isOpen) {
        if (hasBeenOpen && !isOpen) withFrameMillis { button.requestFocus() }
        hasBeenOpen = isOpen
    }
    BackHandler(enabled = isOpen) { onOpenChange(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        val label = stringResource(R.string.mapa_teren_przycisk, shown.name)
        val toggle =
            Modifier
                .focusRequester(button)
                .focusRing(MaterialTheme.colorScheme.primary, CircleShape)
                .focusable()
                .clickable(role = Role.Button) { onOpenChange(!isOpen) }
                .semantics { contentDescription = label }
        AreaPill(name = shown.name, isOpen = isOpen, isRaised = isRaised, modifier = toggle)
        if (isOpen && hasPanel) {
            val panel = Modifier.weight(weight = 1f, fill = false)
            AreaPanel(areas = areas, onClose = { onOpenChange(false) }, onChoose = onChoose, modifier = panel)
        }
    }
}

/**
 * Wygląd przycisku terenu bez zachowania: znak „⊙”, nazwa [name] i znak rozwinięcia, wypełniony przy [isOpen].
 * Nad mapą ([isRaised]) z cieniem, w nagłówku obrysowany jak pole. Służy też do pomiaru wiersza nagłówka.
 *
 * Wymagania: US1.6, N2
 */
@Composable
internal fun AreaPill(name: String, isOpen: Boolean, isRaised: Boolean, modifier: Modifier = Modifier) {
    val row = Modifier.padding(horizontal = Odstepy.s).clearAndSetSemantics {}
    MapTogglePill(isOpen = isOpen, modifier = modifier, rowModifier = row, isRaised = isRaised) {
        Icon(imageVector = MapControlIcons.Area, contentDescription = null)
        Text(
            text = name,
            modifier = Modifier.weight(weight = 1f, fill = false),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = Typografia.wyroznienieWaga,
        )
        Icon(
            imageVector = if (isOpen) ChevronIcons.Up else ChevronIcons.Down,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
    }
}
