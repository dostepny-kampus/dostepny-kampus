/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.feature.capture.R
import io.github.dostepnykampus.feature.capture.location.LocationPermissionState
import io.github.dostepnykampus.feature.capture.location.actionFor
import io.github.dostepnykampus.feature.capture.location.locationSettings

/**
 * Pokazuje komunikat [state] w treści, a czynność zgody przypina w [slot]; [onBackToMap] wraca na mapę.
 *
 * Wymagania: UC7, NFR-27, BR-8, BR-14
 */
@Composable
internal fun QuickLocationPermission(
    slot: QuickPinnedSlot,
    state: LocationPermissionState,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToMap: () -> Unit,
) {
    val action = state.actionFor(onAllow, onOpenSettings)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Odstepy.m)) {
        Text(stringResource(state.messageRes))
        PinnedIn(slot) {
            PinnedButton(text = stringResource(state.actionRes), onClick = action, modifier = Modifier.fillMaxWidth())
        }
        BackToMapButton(onBackToMap)
    }
}

/** Pokazuje brak włączonej lokalizacji i przypina ustawienia dostawców; [onBackToMap] wraca na mapę. Wymagania: UC7 */
@Composable
internal fun QuickLocationOff(slot: QuickPinnedSlot, onBackToMap: () -> Unit) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Odstepy.m)) {
        Text(stringResource(R.string.szybkie_lokalizacja_wylaczona))
        Text(stringResource(R.string.szybkie_lokalizacja_wlacz))
        PinnedIn(slot) {
            PinnedButton(
                text = stringResource(R.string.pomiar_otworz_ustawienia),
                onClick = { context.startActivity(locationSettings()) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        BackToMapButton(onBackToMap)
    }
}

@Composable
private fun BackToMapButton(onBackToMap: () -> Unit) {
    OutlinedAction(onClick = onBackToMap, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.szybkie_wroc_do_mapy))
    }
}
