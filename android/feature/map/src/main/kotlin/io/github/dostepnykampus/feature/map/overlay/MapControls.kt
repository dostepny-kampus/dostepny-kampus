/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Wysokosci
import io.github.dostepnykampus.core.designsystem.icon.ChevronIcons
import io.github.dostepnykampus.core.designsystem.search.SearchFieldLook
import io.github.dostepnykampus.core.map.overlay.MapButton
import io.github.dostepnykampus.core.map.overlay.MapControlIcons
import io.github.dostepnykampus.core.map.overlay.mapControlBorder
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.PanDirection
import io.github.dostepnykampus.feature.map.camera.moved
import io.github.dostepnykampus.feature.map.camera.zoomedIn
import io.github.dostepnykampus.feature.map.camera.zoomedOut

@Composable
@ReadOnlyComposable
private fun fieldBorder(): BorderStroke = BorderStroke(SearchFieldLook.borderWidth, SearchFieldLook.outline)

/**
 * Przycisk kontrolki mapy otwierający panel: pigułka o wysokości celu dotyku, wypełniona, gdy panel jest
 * otwarty ([isOpen]), z cieniem i obwódką kontrolki; [content] w wierszu z odstępami.
 *
 * @param isOpen czy panel przycisku jest otwarty
 * @param modifier zachowanie i opis przycisku
 * @param rowModifier wcięcia i semantyka wiersza treści
 * @param isRaised czy pigułka stoi nad mapą z cieniem; bez tego jest obrysowana jak pole nagłówka, bez cienia
 * @param content ikona i napis przycisku
 */
@Composable
internal fun MapTogglePill(
    isOpen: Boolean,
    modifier: Modifier = Modifier,
    rowModifier: Modifier = Modifier,
    isRaised: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.heightIn(min = CeleDotyku.minimum).then(modifier),
        shape = CircleShape,
        color = if (isOpen) scheme.primaryContainer else scheme.surfaceContainerLowest,
        shadowElevation = if (isRaised) Wysokosci.kontrolkiMapy else 0.dp,
        border = if (isRaised) mapControlBorder() else fieldBorder(),
    ) {
        Row(
            modifier = Modifier.heightIn(min = CeleDotyku.minimum).then(rowModifier),
            horizontalArrangement = Arrangement.spacedBy(Odstepy.xs),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Przyciski mapy V1 według makiety hi-fi: białe koła z cieniem i szewronami w prawym górnym rogu. Strzałki
 * stoją w krzyżu, „Powiększ” i „Pomniejsz” w prawej kolumnie. Każdy przycisk zmienia [camera] bez gestu
 * i oddaje nowy widok przez [onCameraChange] (WCAG 2.5.1, WCAG 2.5.7). Jedna kontrolka to cel dotyku
 * 48 dp, a w nim koło z cieniem; jej nazwę czyta TalkBack, ikona jest tylko ozdobą.
 *
 * Wymagania: NFR-53, NFR-17, NFR-18
 */
@Composable
internal fun MapControls(camera: () -> MapCamera, onCameraChange: (MapCamera) -> Unit, modifier: Modifier = Modifier) {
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
