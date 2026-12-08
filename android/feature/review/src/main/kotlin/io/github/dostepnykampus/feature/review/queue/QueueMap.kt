/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.bar.NavigationIcons
import io.github.dostepnykampus.core.designsystem.card.TextAction
import io.github.dostepnykampus.core.designsystem.layout.currentWindowLayout
import io.github.dostepnykampus.core.designsystem.map.mapReportSignImage
import io.github.dostepnykampus.core.map.CAMPUS_TILE_AREA
import io.github.dostepnykampus.core.map.FrameMap
import io.github.dostepnykampus.core.map.FrameSigns
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.overlay.MapAttribution
import io.github.dostepnykampus.core.map.overlay.MapControls
import io.github.dostepnykampus.core.map.overlay.MapInfoButton
import io.github.dostepnykampus.core.map.overlay.SignNames
import io.github.dostepnykampus.core.map.overlay.SignNode
import io.github.dostepnykampus.core.map.overlay.SignNodes
import io.github.dostepnykampus.core.map.style.FramePoint
import io.github.dostepnykampus.core.map.style.framePointsCamera
import io.github.dostepnykampus.core.map.toCamera
import io.github.dostepnykampus.core.map.toUpdate
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.feature.review.R
import kotlinx.serialization.json.JsonElement
import org.maplibre.android.maps.MapLibreMap

private val MAP_HEIGHT = 340.dp
private const val SHORT_MAP_SHARE = 0.6f
private const val REPORT_IMAGE = "zgloszenie"
private const val STYLE_FILE = "mapa-kolejki.json"
private val FALLBACK = MapCamera(center = GeoPoint(longitude = 17.0605, latitude = 51.1105), zoom = 15.5)

/**
 * Przycisk „Pokaż mapę” albo „Pokaż listę” w wierszu nagłówka „Do sprawdzenia”: ikona obok napisu, a przy dużej
 * czcionce sam napis.
 *
 * Wymagania: US10.4, NFR-19, NFR-53
 *
 * @param isMap czy pokazana jest mapa; wtedy przycisk wraca do listy
 * @param hasIcon czy obok napisu stoi ikona
 * @param onChange przełączenie widoku
 */
@Composable
internal fun QueueViewSwitch(isMap: Boolean, hasIcon: Boolean, onChange: () -> Unit) {
    TextAction(onClick = onChange) {
        if (hasIcon) {
            Icon(imageVector = if (isMap) NavigationIcons.List else NavigationIcons.Map, contentDescription = null)
            Spacer(Modifier.width(Odstepy.s))
        }
        Text(
            text = stringResource(if (isMap) R.string.kolejka_pokaz_liste else R.string.kolejka_widok_mapy),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = Typografia.wyroznienieWaga,
        )
    }
}

/**
 * Mapa kampusu ze znakiem „zgłoszenie do sprawdzenia” przy każdym z [submissions], 340 dp wysokości przy każdej
 * czcionce. Kamera obejmuje wszystkie zgłoszenia, jedno stoi pośrodku. TalkBack czyta opis mapy z liczbą zgłoszeń i
 * nazwy znaków z typem i budynkiem. Przyciski ruchu, legenda z podpisem OSM i podpis mapy leżą na mapie.
 *
 * Wymagania: US10.4, NFR-18, NFR-53, NFR-37
 *
 * @param state kolejka, której zgłoszenia „Do sprawdzenia” leżą na mapie
 * @param buildings kontury budynków jako GeoJSON
 * @param modifier położenie mapy
 */
@Composable
internal fun QueueMap(state: ReviewQueueUiState.Ready, buildings: JsonElement, modifier: Modifier = Modifier) {
    val submissions = state.waiting
    val colors = DostepnyKampusTheme.mapColors
    val density = LocalDensity.current.density
    val images = remember(density, colors) { mapOf(REPORT_IMAGE to mapReportSignImage(density, colors)) }
    val points =
        submissions.map {
            FramePoint(id = it.id, location = it.content.location, image = REPORT_IMAGE, name = signName(it))
        }
    val start = remember(points) { framePointsCamera(points) ?: FALLBACK }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var isInfoOpen by remember { mutableStateOf(false) }
    val window = currentWindowLayout()
    val height =
        if (window.fit.isShortWindow) (window.height * SHORT_MAP_SHARE).coerceAtMost(MAP_HEIGHT) else MAP_HEIGHT
    val count = submissions.size
    val description = pluralStringResource(id = R.plurals.kolejka_mapa_opis, count = count, count)
    Box(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        FrameMap(
            buildings = buildings,
            start = start,
            tileArea = CAMPUS_TILE_AREA,
            styleFile = STYLE_FILE,
            modifier = Modifier.fillMaxWidth().height(MAP_HEIGHT),
            signs = FrameSigns(points = points, images = images),
            onMapReady = { map = it },
        )
        SignNodes(SignNames(points.map { SignNode(id = it.id, text = it.name) }))
        MapControls(
            camera = { map?.toCamera() ?: start },
            onCameraChange = { map?.easeCamera(it.toUpdate()) },
            modifier = Modifier.align(Alignment.TopEnd),
        )
        MapInfoButton(
            isOpen = isInfoOpen,
            onOpenChange = { isInfoOpen = it },
            modifier = Modifier.align(Alignment.BottomStart),
            panel = { panel -> InfoPanel(panel) },
        )
        MapAttribution(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun InfoPanel(modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium) {
        Text(
            text = stringResource(R.string.kolejka_mapa_legenda),
            modifier = Modifier.padding(Odstepy.m),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun signName(submission: Submission): String {
    val content = submission.content
    val type = stringResource(content.titleRes())
    val symbol = content.buildingSymbol
    return if (symbol == null) {
        stringResource(R.string.kolejka_znak_poza, type)
    } else {
        stringResource(R.string.kolejka_znak_nazwa, type, symbol)
    }
}
