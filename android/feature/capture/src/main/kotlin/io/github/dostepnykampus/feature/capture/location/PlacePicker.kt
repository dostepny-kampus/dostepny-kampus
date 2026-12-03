/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.location

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.card.PrimaryAction
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.START_ZOOM
import io.github.dostepnykampus.core.map.camera.shiftedEast
import io.github.dostepnykampus.core.map.camera.shiftedNorth
import io.github.dostepnykampus.core.map.overlay.MapButton
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.capture.R

/**
 * Okno z mapą konturów budynków do wskazania miejsca zgłoszenia, gdy telefon nie ustalił pozycji. Mapa startuje
 * przy budynku głównym; strzałki i przyciski powiększenia działają bez przeciągania. [onPick] dostaje punkt pod
 * znacznikiem w środku mapy, a [onDismiss] zamyka okno bez wyboru.
 *
 * Wymagania: US4.1, NFR-23, NFR-53
 */
@Composable
internal fun PlacePicker(buildings: PickerBuildings, onPick: (GeoPoint) -> Unit, onDismiss: () -> Unit) {
    var camera by remember { mutableStateOf(MapCamera(center = startPoint(buildings.items), zoom = START_ZOOM)) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column {
                Text(
                    text = stringResource(R.string.wybor_miejsca_tytul),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(Odstepy.m).semantics { heading() },
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    PlaceCanvas(
                        buildings = buildings,
                        camera = camera,
                        onPan = { east, north ->
                            camera = camera.shiftedEast(dp = -east.toDouble()).shiftedNorth(dp = north.toDouble())
                        },
                    )
                    PlaceControls(
                        camera = camera,
                        onChange = { camera = it },
                        modifier = Modifier.align(Alignment.TopEnd).padding(Odstepy.s),
                    )
                }
                PickerActions(onPick = { onPick(camera.center) }, onDismiss = onDismiss)
            }
        }
    }
}

/**
 * Przycisk „Wybierz miejsce na mapie”, który otwiera [PlacePicker] z [buildings], gdy katalog jest wczytany;
 * punkt zatwierdzony w oknie trafia do [onPick].
 *
 * Wymagania: US4.1, NFR-17
 */
@Composable
internal fun PlaceAction(buildings: PickerBuildings?, onPick: (GeoPoint) -> Unit) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    OutlinedAction(
        onClick = { isPicking = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.przycisk),
    ) {
        Text(stringResource(R.string.szybkie_wybierz_na_mapie))
    }
    if (isPicking && buildings != null) {
        PlacePicker(
            buildings = buildings,
            onPick = { point ->
                isPicking = false
                onPick(point)
            },
            onDismiss = { isPicking = false },
        )
    }
}

@Composable
private fun PickerActions(onPick: () -> Unit, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Odstepy.m),
        verticalArrangement = Arrangement.spacedBy(Odstepy.s),
    ) {
        PrimaryAction(onClick = onPick, modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.przycisk)) {
            Text(stringResource(R.string.wybor_miejsca_zatwierdz))
        }
        OutlinedAction(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.przycisk)) {
            Text(stringResource(R.string.budynek_anuluj))
        }
    }
}

@Composable
private fun PlaceControls(camera: MapCamera, onChange: (MapCamera) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier) {
        PICKER_CONTROLS.forEach { control ->
            MapButton(name = control.name, icon = control.icon, onClick = { onChange(control.move(camera)) })
        }
    }
}
