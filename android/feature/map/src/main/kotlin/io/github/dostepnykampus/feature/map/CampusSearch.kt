/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.bar.NavigationIcons
import io.github.dostepnykampus.core.designsystem.card.TextAction
import io.github.dostepnykampus.core.designsystem.icon.AssistantIconButton
import io.github.dostepnykampus.core.designsystem.icon.AssistantPillButton
import io.github.dostepnykampus.core.designsystem.icon.pathIcon
import io.github.dostepnykampus.core.designsystem.layout.HeaderedPane
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import io.github.dostepnykampus.core.designsystem.search.SearchFieldLook
import io.github.dostepnykampus.core.designsystem.status.OfflineLine
import io.github.dostepnykampus.core.model.room.FoundRoom
import io.github.dostepnykampus.feature.map.area.AreaList
import io.github.dostepnykampus.feature.map.area.AreaOrder
import io.github.dostepnykampus.feature.map.area.AreaPill
import io.github.dostepnykampus.feature.map.area.MapAreaSwitch
import io.github.dostepnykampus.feature.map.area.MapAreas
import io.github.dostepnykampus.feature.map.building.BuildingList
import io.github.dostepnykampus.feature.map.search.FieldRowWithArea
import io.github.dostepnykampus.feature.map.search.HeaderArea
import io.github.dostepnykampus.feature.map.search.SearchFocus
import io.github.dostepnykampus.feature.map.search.SearchResults
import io.github.dostepnykampus.feature.map.search.releasesSearchOnBlankTap
import io.github.dostepnykampus.feature.map.search.searchRelease
import kotlinx.coroutines.flow.drop

private val ListIcon =
    pathIcon("M3 13h2v-2H3v2zm0 4h2v-2H3v2zm0-8h2V7H3v2zm4 4h14v-2H7v2zm0 4h14v-2H7v2zM7 7v2h14V7H7z")
private val ClearIcon =
    pathIcon("M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z")

/**
 * Góra V1: wiersz tytułu z przejściem między mapą a listą, pole symbolu budynku i wynik pod nimi. Pole przyjmuje zapis
 * „c13” i szuka bez sieci; tekst, który nie jest symbolem, daje kartę „brak wyniku”, która przy mapie prowadzi do
 * listy. Przy liście pole zawęża listę.
 *
 * Wymagania: NFR-19, US1.1, UC1, NFR-21, NFR-20, NFR-53, NFR-18, US2.5, NFR-11, US1.8, NFR-15, N2
 *
 * @param ui katalog budynków, wynik wyszukiwania z modelu widoku (pokazany tylko dla zapytania z pola), stan
 *   internetu i chwila pobrania danych do [OfflineLine] oraz bariery do kart listy budynków
 * @param onSearch nowe zapytanie z pola, do policzenia w modelu widoku
 * @param isList czy widok to lista; wtedy pod górą jest lista budynków, a w niskim oknie góra chowa się przy
 *   przewijaniu listy
 * @param areas tereny w kolejności nagłówków listy budynków
 * @param onListChange wybór widoku w wierszu tytułu albo przejście do listy z karty „brak wyniku”
 * @param onBuildingClick symbol wybranego wyniku albo budynku z listy; ekran otwiera V2 i zaznacza budynek. Wybór
 *   zdejmuje fokus z pola, chowa klawiaturę ekranową i wyniki, a tekst w polu zostaje; utrata fokusu z innego powodu
 *   też chowa wyniki. Wyniki wracają po dotknięciu pola albo zmianie tekstu. Pierwsze „Wstecz” zamyka V2
 * @param modifier położenie nad mapą, na całą jej szerokość; przy liście cała wysokość nad paskiem dolnym
 * @param onRoomClick wybrany wynik sali; wybór chowa wyniki i klawiaturę jak wybór budynku
 * @param onBarHeight wysokość w pikselach wiersza tytułu, pola i wiersza bez internetu, bez wyników: tę część mapy
 *   kamera traktuje jako zasłoniętą, więc wpisywanie nie przesuwa mapy
 * @param searchFocus fokus pola widziany przez mapę i listę
 * @param area przycisk terenu na początku wiersza nagłówka w niskim oknie, gdy się mieści; `null` bez niego
 * @param onAssistantClick otwarcie arkusza asystenta głosowego; `null` ukrywa przycisk
 */
@Composable
internal fun CampusSearch(
    ui: CampusMapUiState,
    onSearch: (String) -> Unit,
    isList: Boolean,
    areas: AreaOrder,
    onListChange: (Boolean) -> Unit,
    onBuildingClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRoomClick: (FoundRoom) -> Unit = {},
    onBarHeight: (Int) -> Unit = {},
    searchFocus: SearchFocus? = null,
    area: HeaderArea? = null,
    onAssistantClick: (() -> Unit)? = null,
) {
    val field = rememberTextFieldState()
    val query = field.text.toString()
    var isHidden by rememberSaveable { mutableStateOf(false) }
    SideEffect { onSearch(query) }
    LaunchedEffect(field) { snapshotFlow { field.text.toString() }.drop(1).collect { isHidden = false } }
    val showList = {
        field.clearText()
        onListChange(true)
    }
    val release = searchRelease { isHidden = true }
    val choose = { symbol: String ->
        release()
        onBuildingClick(symbol)
    }
    val top =
        @Composable {
            SearchTop(
                field = field,
                isList = isList,
                ui = ui,
                onListChange = onListChange,
                onShowResults = { isHidden = !it },
                onBarHeight = onBarHeight,
                searchFocus = searchFocus,
                area = area,
                onAssistantClick = onAssistantClick,
            )
        }
    val results =
        @Composable {
            SearchResults(
                search = ui.search,
                query = query,
                isList = isList,
                isHidden = isHidden,
                areas = areas,
                onBuildingClick = choose,
                onRoomClick = onRoomClick,
                onRelease = release,
                onShowList = showList,
            )
        }
    if (isList) {
        CampusListPane(
            top = top,
            results = results,
            ui = ui,
            query = query,
            areas = areas,
            onBuildingClick = choose,
            searchFocus = searchFocus,
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        Column(modifier.fillMaxWidth()) {
            top()
            results()
        }
    }
}

@Composable
private fun CampusListPane(
    top: @Composable () -> Unit,
    results: @Composable () -> Unit,
    ui: CampusMapUiState,
    query: String,
    areas: AreaOrder,
    onBuildingClick: (String) -> Unit,
    searchFocus: SearchFocus?,
    modifier: Modifier = Modifier,
) {
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    HeaderedPane(header = top, modifier = modifier.windowInsetsPadding(insets)) {
        results()
        BuildingList(
            catalog = ui.catalog,
            query = query,
            areas = areas,
            search = ui.search,
            onBuildingClick = onBuildingClick,
            modifier = Modifier.weight(1f).releasesSearchOnBlankTap(searchFocus),
            barriers = ui.knownBarriers,
        )
    }
}

@Composable
private fun SearchTop(
    field: TextFieldState,
    isList: Boolean,
    ui: CampusMapUiState,
    onListChange: (Boolean) -> Unit,
    onShowResults: (Boolean) -> Unit,
    onBarHeight: (Int) -> Unit,
    searchFocus: SearchFocus?,
    area: HeaderArea?,
    onAssistantClick: (() -> Unit)?,
) {
    Column(
        Modifier
            .onSizeChanged { onBarHeight(it.height) }
            .onFocusChanged { focus -> searchFocus?.onField(isFocused = focus.hasFocus) },
    ) {
        SearchHeader(
            field = field,
            onFieldTap = { onShowResults(true) },
            onFieldLeave = { onShowResults(false) },
            isList = isList,
            onListChange = onListChange,
            area = area,
            onAssistantClick = onAssistantClick,
        )
        if (!ui.isOnline) OfflineLine(ui.syncedAt)
    }
}

@Composable
private fun SearchHeader(
    field: TextFieldState,
    onFieldTap: () -> Unit,
    onFieldLeave: () -> Unit,
    isList: Boolean,
    onListChange: (Boolean) -> Unit,
    area: HeaderArea?,
    onAssistantClick: (() -> Unit)?,
) {
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val fit = currentLayoutFit()
    val title = stringResource(R.string.mapa_kampusu)
    val named = if (fit.isShortWindow) Modifier.semantics { paneTitle = title } else Modifier
    if (!fit.isShortWindow) SideEffect { area?.onFit(false) }
    val focus = remember { FieldFocus() }
    val onFocus = { isFocused: Boolean -> if (focus.isLost(isFocused)) onFieldLeave() }
    Surface(Modifier.fillMaxWidth().then(named), color = MaterialTheme.colorScheme.surface) {
        Column {
            Column(
                Modifier
                    .windowInsetsPadding(insets)
                    .padding(horizontal = Odstepy.m, vertical = if (fit.isShortWindow) Odstepy.xs else Odstepy.s),
                verticalArrangement = Arrangement.spacedBy(Odstepy.s),
            ) {
                if (fit.isShortWindow) {
                    FieldRowWithArea(
                        area = area,
                        field = { SymbolField(state = field, onTap = onFieldTap, onFocus = onFocus) },
                        end = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
                            ) {
                                if (onAssistantClick != null) {
                                    AssistantPillButton(
                                        onClick = onAssistantClick,
                                        label = stringResource(R.string.mapa_asystent),
                                    )
                                }
                                ViewButton(isList = isList, hasIcon = !fit.isLargeText, onListChange = onListChange)
                            }
                        },
                    )
                } else {
                    TitleRow(isList, onListChange, onAssistantClick = onAssistantClick.takeIf { fit.isLargeText })
                    FieldWithAssistant(
                        field = field,
                        onTap = onFieldTap,
                        onFocus = onFocus,
                        onAssistantClick = onAssistantClick.takeIf { !fit.isLargeText },
                    )
                }
            }
            HorizontalDivider(thickness = Obramowania.ramka, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun FieldWithAssistant(
    field: TextFieldState,
    onTap: () -> Unit,
    onFocus: (Boolean) -> Unit,
    onAssistantClick: (() -> Unit)?,
) {
    if (onAssistantClick == null) {
        SymbolField(state = field, onTap = onTap, onFocus = onFocus)
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
        ) {
            Box(Modifier.weight(1f)) { SymbolField(state = field, onTap = onTap, onFocus = onFocus) }
            AssistantIconButton(
                onClick = onAssistantClick,
                contentDescription = stringResource(R.string.mapa_otworz_asystenta),
            )
        }
    }
}

@Composable
private fun TitleRow(isList: Boolean, onListChange: (Boolean) -> Unit, onAssistantClick: (() -> Unit)?) {
    val title: @Composable () -> Unit = {
        Text(
            text = stringResource(R.string.mapa_kampusu),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
    }
    if (currentLayoutFit().isLargeText) {
        Column {
            title()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
            ) {
                ViewButton(isList = isList, hasIcon = false, onListChange = onListChange)
                if (onAssistantClick != null) {
                    AssistantPillButton(
                        onClick = onAssistantClick,
                        label = stringResource(R.string.mapa_asystent),
                    )
                }
            }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { title() }
            ViewButton(isList = isList, hasIcon = true, onListChange = onListChange)
        }
    }
}

@Composable
private fun ViewButton(isList: Boolean, hasIcon: Boolean, onListChange: (Boolean) -> Unit) {
    TextAction(onClick = { onListChange(!isList) }) {
        if (hasIcon) {
            Icon(imageVector = if (isList) NavigationIcons.Map else ListIcon, contentDescription = null)
            Spacer(Modifier.width(Odstepy.s))
        }
        Text(
            text = stringResource(if (isList) R.string.mapa_pokaz_widok_mapy else R.string.mapa_pokaz_liste),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = Typografia.wyroznienieWaga,
        )
    }
}

@Composable
private fun rememberTapSource(onTap: () -> Unit): MutableInteractionSource {
    val interactions = remember { MutableInteractionSource() }
    val tap by rememberUpdatedState(onTap)
    LaunchedEffect(interactions) {
        interactions.interactions.collect { if (it is PressInteraction.Release) tap() }
    }
    return interactions
}

@Composable
private fun SymbolField(state: TextFieldState, onTap: () -> Unit, onFocus: (Boolean) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val interactions = rememberTapSource(onTap)
    val scheme = MaterialTheme.colorScheme
    val colors =
        OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SearchFieldLook.container,
            unfocusedContainerColor = SearchFieldLook.container,
            unfocusedBorderColor = SearchFieldLook.outline,
        )
    val textStyle = LocalTextStyle.current.merge(TextStyle(color = scheme.onSurface))
    val material =
        OutlinedTextFieldDefaults.decorator(
            state = state,
            enabled = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            outputTransformation = null,
            interactionSource = interactions,
            leadingIcon = { Icon(SearchFieldLook.icon, contentDescription = null) },
            trailingIcon = { if (state.text.isNotEmpty()) ClearButton { state.clearText() } },
            colors = colors,
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = true,
                    isError = false,
                    interactionSource = interactions,
                    colors = colors,
                    shape = SearchFieldLook.shape,
                    focusedBorderThickness = SearchFieldLook.borderWidth,
                    unfocusedBorderThickness = SearchFieldLook.borderWidth,
                )
            },
        )
    val name = stringResource(R.string.mapa_szukaj_podpowiedz)
    BasicTextField(
        state = state,
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = OutlinedTextFieldDefaults.MinHeight)
                .onFocusChanged { onFocus(it.isFocused) }
                .semantics { contentDescription = name },
        textStyle = textStyle,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
        onKeyboardAction = { keyboard?.hide() },
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interactions,
        cursorBrush = SolidColor(scheme.primary),
        decorator =
            TextFieldDecorator { inner ->
                material.Decoration {
                    FieldWithHint(isEmpty = state.text.isEmpty(), style = textStyle, content = inner)
                }
            },
    )
}

@Composable
private fun FieldWithHint(isEmpty: Boolean, style: TextStyle, content: @Composable () -> Unit) {
    val fit = currentLayoutFit()
    val isWrapped = isEmpty && fit.isLargeText && !fit.isShortWindow
    Box(contentAlignment = Alignment.CenterStart, propagateMinConstraints = true) {
        Text(
            text = stringResource(R.string.mapa_szukaj_podpowiedz),
            modifier = (if (isEmpty) Modifier else Modifier.alpha(0f)).clearAndSetSemantics {},
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (isWrapped) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
            style = style,
        )
        content()
    }
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(ClearIcon, contentDescription = stringResource(R.string.mapa_wyczysc_pole))
    }
}

/**
 * Fokus pola symbolu. Utrata liczy się tylko po wcześniejszym fokusie: nowy ekran po obrocie albo zmianie czcionki
 * zaczyna bez fokusu i nie chowa wyników zapisanych przed zmianą.
 *
 * Wymagania: NFR-22
 */
internal class FieldFocus {
    private var isFocused = false

    /** Czy przejście do [isNowFocused] to utrata fokusu, który pole miało. */
    fun isLost(isNowFocused: Boolean): Boolean {
        val isLostNow = isFocused && !isNowFocused
        isFocused = isNowFocused
        return isLostNow
    }
}

/**
 * Przycisk terenu dla wiersza nagłówka niskiego okna, gdy nagłówek jest nad mapą ([isShown]); otwiera ten sam
 * panel [link] co przycisk na mapie, a [onFit] dostaje, czy zmieścił się przed polem. `null` bez terenów.
 *
 * Wymagania: N2, US1.7
 */
internal fun MapAreas.headerArea(link: PanelLink, isShown: Boolean, onFit: (Boolean) -> Unit): HeaderArea? {
    val shown = choices.firstOrNull()?.takeIf { isShown } ?: return null
    val isOpen = link.open == MapPanelKind.Area
    return HeaderArea(
        button = {
            MapAreaSwitch(
                areas = AreaList(choices),
                isOpen = isOpen,
                onOpenChange = { link.onChange(MapPanelKind.Area.takeIf { _ -> it }) },
                onChoose = {},
                hasPanel = false,
                isRaised = false,
            )
        },
        probe = { AreaPill(name = shown.name, isOpen = isOpen, isRaised = false) },
        onFit = onFit,
    )
}
