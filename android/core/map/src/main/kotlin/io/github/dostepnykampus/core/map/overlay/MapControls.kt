/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.core.map.R
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.PanDirection
import io.github.dostepnykampus.core.map.camera.moved
import io.github.dostepnykampus.core.map.camera.zoomedIn
import io.github.dostepnykampus.core.map.camera.zoomedOut

/**
 * Przyciski mapy V1 według makiety hi-fi: białe koła z cieniem i szewronami w prawym górnym rogu. Strzałki
 * stoją w krzyżu, „Powiększ” i „Pomniejsz” w prawej kolumnie. Każdy przycisk zmienia [camera] bez gestu
 * i oddaje nowy widok przez [onCameraChange] (WCAG 2.5.1, WCAG 2.5.7). Jedna kontrolka to cel dotyku
 * 48 dp, a w nim koło z cieniem; jej nazwę czyta TalkBack, ikona jest tylko ozdobą.
 *
 * Wymagania: NFR-53, NFR-17, NFR-18
 */
@Composable
public fun MapControls(camera: () -> MapCamera, onCameraChange: (MapCamera) -> Unit, modifier: Modifier = Modifier) {
    val move = { direction: PanDirection -> onCameraChange(camera().moved(direction)) }
    Column(modifier.padding(Odstepy.s)) {
        Row {
            Spacer(Modifier.size(CeleDotyku.minimum))
            MapButton(R.string.mapa_przesun_w_gore, ChevronIcons.Up, onClick = { move(PanDirection.UP) })
            MapButton(R.string.mapa_powieksz, MapControlIcons.Plus, onClick = { onCameraChange(camera().zoomedIn()) })
        }
        Row {
            MapButton(R.string.mapa_przesun_w_lewo, ChevronIcons.Left, onClick = { move(PanDirection.LEFT) })
            Spacer(Modifier.size(CeleDotyku.minimum))
            MapButton(R.string.mapa_przesun_w_prawo, ChevronIcons.Right, onClick = { move(PanDirection.RIGHT) })
        }
        Row {
            Spacer(Modifier.size(CeleDotyku.minimum))
            MapButton(R.string.mapa_przesun_w_dol, ChevronIcons.Down, onClick = { move(PanDirection.DOWN) })
            MapButton(
                R.string.mapa_pomniejsz,
                MapControlIcons.Minus,
                onClick = { onCameraChange(camera().zoomedOut()) },
            )
        }
    }
}
