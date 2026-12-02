/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.Wysokosci
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.designsystem.layout.SideSheetWidth
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.area.AreaList
import io.github.dostepnykampus.feature.map.area.AreaNotice
import io.github.dostepnykampus.feature.map.area.AreaPanelContent
import io.github.dostepnykampus.feature.map.area.MapAreaSwitch
import io.github.dostepnykampus.feature.map.area.MapAreas
import io.github.dostepnykampus.feature.map.area.rememberNoticeAlpha
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.overlay.FullCard
import io.github.dostepnykampus.feature.map.overlay.LegendContent
import io.github.dostepnykampus.feature.map.overlay.MapControls
import io.github.dostepnykampus.feature.map.overlay.MapControlsLayout
import io.github.dostepnykampus.feature.map.overlay.MapInfo
import io.github.dostepnykampus.feature.map.overlay.OSM_COPYRIGHT
import io.github.dostepnykampus.feature.map.overlay.SideCard
import io.github.dostepnykampus.feature.map.overlay.dataDay
import io.github.dostepnykampus.feature.map.overlay.mapControlBorder
import io.github.dostepnykampus.feature.map.scene.MapSceneState
import java.time.LocalDate

@Composable
private fun NoticeAndAttribution(
    areas: MapAreas,
    motion: MapMotion?,
    hasNotice: Boolean,
    hasInfoButton: Boolean,
    modifier: Modifier = Modifier,
) {
    val noticeAlpha = rememberNoticeAlpha(shift = areas.notice, motion = motion)
    val isNoticeReady by remember(noticeAlpha) { derivedStateOf { noticeAlpha.value > 0f } }
    Column(modifier) {
        areas.notice?.takeIf { hasNotice && isNoticeReady }?.let { shift ->
            AreaNotice(
                shift = shift,
                isNew = areas.isNoticeNew,
                onShow = areas::noticeShown,
                modifier = Modifier.graphicsLayer { alpha = noticeAlpha.value },
            )
        }
        val attributionEndPadding = if (hasInfoButton) CeleDotyku.minimum + Odstepy.s else 0.dp
        OsmAttribution(modifier = Modifier.padding(end = attributionEndPadding))
    }
}

/**
 * Nakładka mapy V1: przyciski powiększania i przesuwania, przycisk terenu, „ⓘ” z legendą, podpis OSM, po zmianie
 * terenu napis „Pokazuję teren: …” i nad nimi [content]. Otwarty panel zasłania przyciski, które by na nim leżały;
 * dotknięcie mapy obok panelu terenu zamyka go. Otwarty panel jest stanem zapisywanym. Nad małą kartą V2 zostają
 * tylko przyciski powiększania i przesuwania, podpis OSM i napis o zmianie terenu tuż nad kartą.
 *
 * Wymagania: NFR-53, US1.6, US1.7, NFR-37, US1.8, US2.8
 *
 * @param camera widok kamery, od którego liczą się przyciski mapy; czytany dopiero przy dotknięciu przycisku
 * @param hasControls czy mapa ma przyciski powiększania i przesuwania; nie ma ich przy otwartej klawiaturze
 *  ani nad arkuszem V2, gdy wolnej mapy jest mniej niż 300 dp
 * @param dataDay dzień danych pokazany w legendzie pod „ⓘ”
 * @param onCameraChange widok kamery po dotknięciu przycisku mapy
 * @param areas tereny mapy: lista do panelu „Teren na mapie” i wybór terenu
 * @param onAreaShow prostokąt budynków terenu wybranego w panelu
 * @param modifier wymiary nakładki, zwykle cała mapa bez części zasłoniętej
 * @param hasPanels czy mapa ma przycisk terenu i „ⓘ”; nie ma ich nad arkuszem V2
 * @param hasNotice czy mapa może pokazać napis o zmianie terenu; nie przy otwartej klawiaturze
 * @param hasPlan czy na mapie widać plan piętra, którego pozycje pokazuje legenda pod „ⓘ”
 * @param hasMissingPlan czy środek przybliżonej mapy jest nad budynkiem podstawowym bez otwartej karty
 * @param motion ruchy mapy do budynku; nowy napis o zmianie terenu czeka do końca przelotu
 * @param controlsCover część dołu zasłonięta przez arkusz V1, poza obszarem przycisków i kolumny pięter; podpis mapy
 *  i „ⓘ” pod arkuszem nie są wtedy osiągalne dla TalkBack
 * @param panel otwarty panel z zewnątrz nakładki; `null` trzyma go sama nakładka, przy przyciskach
 * @param start elementy przy lewej krawędzi pod przyciskiem terenu, np. kolumna pięter; nie ma ich przy otwartym
 *  panelu terenu
 * @param content elementy nad nakładką
 */
@Composable
internal fun MapOverlay(
    camera: () -> MapCamera,
    hasControls: Boolean,
    dataDay: LocalDate?,
    onCameraChange: (MapCamera) -> Unit,
    areas: MapAreas,
    onAreaShow: (CampusBounds) -> Unit,
    modifier: Modifier = Modifier,
    hasPanels: Boolean = hasControls,
    hasNotice: Boolean = hasPanels,
    hasPlan: Boolean = false,
    hasMissingPlan: Boolean = false,
    motion: MapMotion? = null,
    controlsCover: Dp = 0.dp,
    panel: PanelLink? = null,
    start: @Composable ColumnScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    var saved by rememberSaveable { mutableStateOf<MapPanelKind?>(null) }
    val link = panel ?: PanelLink(open = saved, onChange = { saved = it }, placement = SheetPlacement.Bottom)
    val open = link.open.takeIf { hasPanels && controlsCover == 0.dp }
    val inline = open.takeIf { link.isInline }
    Box(modifier) {
        if (inline == MapPanelKind.Area) {
            Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { link.onChange(null) } })
        }
        MapControlsLayout(
            modifier = Modifier.matchParentSize().padding(bottom = controlsCover),
            reserveFooter = controlsCover == 0.dp,
            mapControls = {
                if (hasControls && inline == null) {
                    MapControls(
                        camera = camera,
                        onCameraChange = { moved ->
                            areas.acknowledge()
                            onCameraChange(moved)
                        },
                    )
                }
            },
            areaSwitch = {
                MapAreaSelection(
                    areas = areas,
                    isVisible = hasPanels && inline != MapPanelKind.Info && controlsCover == 0.dp,
                    hasSwitch = link.hasSwitchOnMap,
                    isOpen = open == MapPanelKind.Area,
                    hasMissingPlan = hasMissingPlan,
                    onOpenChange = { isOpening -> link.onChange(MapPanelKind.Area.takeIf { isOpening }) },
                    hasPanel = link.isInline,
                    onAreaShow = onAreaShow,
                )
            },
            floorColumn = { if (inline != MapPanelKind.Area) Column(content = start) },
        )
        NoticeAndAttribution(
            areas = areas,
            motion = motion,
            hasNotice = hasNotice && inline == null,
            hasInfoButton = hasPanels,
            modifier = Modifier.align(Alignment.BottomStart).underSheet(controlsCover),
        )
        if (hasPanels) {
            MapInfo(
                isOpen = open == MapPanelKind.Info,
                dataDay = dataDay,
                onOpenChange = { link.onChange(MapPanelKind.Info.takeIf { _ -> it }) },
                modifier = Modifier.align(Alignment.BottomEnd).underSheet(controlsCover),
                hasPlan = hasPlan,
                hasPanel = link.isInline,
            )
        }
        content()
    }
}

private fun Modifier.underSheet(cover: Dp): Modifier = if (cover > 0.dp) clearAndSetSemantics {} else this

@Composable
private fun MissingPlanNotice() {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Odstepy.s, vertical = Odstepy.xs),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = Wysokosci.kontrolkiMapy,
        border = mapControlBorder(),
    ) {
        Text(
            text = stringResource(R.string.karta_bez_planu),
            modifier = Modifier.padding(Odstepy.m).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = Typografia.wyroznienieWaga,
        )
    }
}

@Composable
private fun MapAreaSelection(
    areas: MapAreas,
    isVisible: Boolean,
    hasSwitch: Boolean,
    isOpen: Boolean,
    hasMissingPlan: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onAreaShow: (CampusBounds) -> Unit,
    hasPanel: Boolean,
) {
    if (!isVisible) return
    Column {
        if (hasSwitch) {
            MapAreaSwitch(
                areas = AreaList(areas.choices),
                isOpen = isOpen,
                onOpenChange = onOpenChange,
                onChoose = { name ->
                    areas.show(name)?.let(onAreaShow)
                    onOpenChange(false)
                },
                modifier = Modifier.padding(start = Odstepy.s, top = Odstepy.s, end = Odstepy.s),
                hasPanel = hasPanel,
            )
        }
        if (hasMissingPlan && !isOpen) MissingPlanNotice()
    }
}

@Composable
private fun OsmAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val openCopyright = stringResource(R.string.mapa_osm_otworz_prawa)
    Box(
        modifier =
            modifier
                .padding(horizontal = Odstepy.s)
                .clickable(onClickLabel = openCopyright, role = Role.Button) { uriHandler.openUri(OSM_COPYRIGHT) }
                .heightIn(min = CeleDotyku.minimum),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shadowElevation = Wysokosci.kontrolkiMapy,
            border = mapControlBorder(),
        ) {
            Text(
                text = stringResource(R.string.mapa_osm_podpis),
                modifier = Modifier.padding(horizontal = Odstepy.s),
                textDecoration = TextDecoration.Underline,
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontSize = Typografia.podpisOsm,
                        lineHeight = TextUnit.Unspecified,
                    ),
            )
        }
    }
}

/** Panel otwarty na mapie V1. Naraz otwarty jest najwyżej jeden, więc stanem jest jedna wartość. */
internal enum class MapPanelKind { Area, Info }

/**
 * Panel mapy V1 otwarty z zewnątrz nakładki: [open] to otwarty panel albo `null`, a [onChange] go zmienia. Panel
 * stoi tak jak arkusze nad mapą w tym oknie ([placement]): przy swoim przycisku zamiast od dołu, w miejscu arkusza
 * z boku mapy albo na cały ekran zamiast mapy. [isSwitchAbove], gdy przycisk terenu stoi w nagłówku niskiego okna,
 * a [isUnderCard], gdy otwarta jest karta V2 albo karta sali; w obu przypadkach nakładka go nie pokazuje.
 *
 * Wymagania: US1.4, US1.7, NFR-20, NFR-22, NFR-51
 */
internal data class PanelLink(
    val open: MapPanelKind?,
    val onChange: (MapPanelKind?) -> Unit,
    val placement: SheetPlacement,
    val isSwitchAbove: Boolean = false,
    val isUnderCard: Boolean = false,
) {
    /** Przycisk terenu stoi na mapie: nie w nagłówku i nie przy otwartej karcie. */
    val hasSwitchOnMap: Boolean
        get() = !isSwitchAbove && !isUnderCard

    /** Panel stoi przy swoim przycisku na mapie. */
    val isInline: Boolean
        get() = placement == SheetPlacement.Bottom

    /** Otwarty panel zajmuje cały ekran zamiast mapy. */
    val isFull: Boolean
        get() = open != null && placement == SheetPlacement.Full
}

/** Panel mapy otwarty po obrocie ekranu tak samo jak przed nim, pokazany sposobem [placement]. Wymagania: NFR-22 */
@Composable
internal fun rememberPanelLink(placement: SheetPlacement): PanelLink {
    var open by rememberSaveable { mutableStateOf<MapPanelKind?>(null) }
    return PanelLink(open = open, onChange = { open = it }, placement = placement)
}

/**
 * Arkusz z panelem mapy ([PanelLink]) pokazanym tak jak arkusze w [ScreenSheet.placement]; [isSwitchAbove], gdy
 * przycisk terenu stoi w nagłówku nad mapą, a [isUnderCard], gdy otwarta jest karta V2 albo karta sali.
 *
 * Wymagania: NFR-22, N2
 */
@Composable
internal fun ScreenSheet.linked(isSwitchAbove: Boolean, isUnderCard: Boolean): ScreenSheet =
    copy(
        link = rememberPanelLink(placement = placement).copy(isSwitchAbove = isSwitchAbove, isUnderCard = isUnderCard),
    )

/**
 * Otwarty panel w miejscu arkusza z boku mapy: „Teren na mapie” z terenami [areas], których wybór przenosi kamerę
 * sceny [state], albo legenda z dniem danych katalogu [catalog] i częścią planu, gdy widać plan [plan]; `null`, gdy
 * panel stoi gdzie indziej albo żaden nie jest otwarty.
 *
 * Wymagania: US1.4, US1.7, NFR-22, NFR-51
 */
internal fun PanelLink.sheet(
    areas: MapAreas,
    catalog: BuildingCatalog?,
    plan: ShownPlan?,
    state: MapSceneState,
): (@Composable BoxScope.() -> Unit)? {
    val shown = open?.takeIf { placement == SheetPlacement.Side } ?: return null
    return {
        SideCard(Modifier.width(SideSheetWidth)) {
            PanelContent(shown = shown, areas = areas, catalog = catalog, plan = plan, state = state)
        }
    }
}

/**
 * Otwarty panel na cały ekran zamiast mapy, gdy [PanelLink.isFull]: ta sama treść co w [sheet], z „Zamknij”
 * w nagłówku panelu.
 *
 * Wymagania: US1.4, US1.7, NFR-20, NFR-22
 */
@Composable
internal fun PanelLink.FullPanel(areas: MapAreas, catalog: BuildingCatalog?, plan: ShownPlan?, state: MapSceneState) {
    val shown = open?.takeIf { isFull } ?: return
    FullCard { PanelContent(shown = shown, areas = areas, catalog = catalog, plan = plan, state = state) }
}

@Composable
private fun PanelLink.PanelContent(
    shown: MapPanelKind,
    areas: MapAreas,
    catalog: BuildingCatalog?,
    plan: ShownPlan?,
    state: MapSceneState,
) {
    val close = { onChange(null) }
    when (shown) {
        MapPanelKind.Area -> {
            val choose = { name: String ->
                areas.show(name)?.let { state.land(buildings = it, area = areas.current?.bounds) }
                close()
            }
            AreaPanelContent(areas = AreaList(areas.choices), onClose = close, onChoose = choose)
        }

        MapPanelKind.Info -> {
            LegendContent(dataDay = catalog?.dataDay(), hasPlan = plan != null, onClose = close)
        }
    }
}
