/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.bar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import io.github.dostepnykampus.core.designsystem.Ikony
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.layout.SideBarItemWidth

private const val LABEL_MIN_GROWTH_AT_LARGE_FONT = 1.3f
private val ShortWordBeforeSpace = Regex("""(?<=(^|\s)[aiouwzAIOUWZ]) """)

/** Pozycja paska dolnego: napis [label] pod ikoną [icon]. */
public data class BottomBarItem(val label: String, val icon: ImageVector)

/** Pozycje paska dolnego od lewej; w napisach po jednoliterowych słowach stoi twarda spacja. */
@Immutable
public class BottomBarItems(items: List<BottomBarItem>) {
    internal val entries = items.map { it.copy(label = keepShortWordsWithNext(it.label)) }
}

/**
 * Pasek dolny z pozycjami [items] w jednym rzędzie, wybrana [selectedIndex]; dotknięcie wywołuje [onSelect] z numerem
 * pozycji. Stoi poza przewijaną treścią, więc się nie chowa; TalkBack czyta napis, rolę karty i stan wybrany. Napisy
 * mają jeden rozmiar i najwyżej dwa wiersze: rosną z czcionką, dopóki najdłuższe słowo mieści się w pozycji, ale co
 * najmniej 1,3 raza. Po jednoliterowym słowie stoi twarda spacja („Konto / i praca”). Wybrana pozycja ma wskaźnik
 * `primaryContainer` i pogrubiony napis.
 *
 * Wymagania: NFR-52, NFR-18, NFR-20
 */
@Composable
public fun BottomBar(
    items: BottomBarItems,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val iconSize = Modifier.size(Ikony.rozmiar)
    Column(modifier = modifier) {
        HorizontalDivider(thickness = Obramowania.ramka, color = colors.outlineVariant)
        NavigationBar(
            containerColor = colors.surfaceContainerLow,
            windowInsets =
                NavigationBarDefaults.windowInsets.add(
                    WindowInsets(left = Odstepy.s, top = Odstepy.s, right = Odstepy.s),
                ),
        ) {
            items.entries.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                NavigationBarItem(
                    modifier = Modifier.focusRing(colors.primary, MaterialTheme.shapes.medium),
                    selected = isSelected,
                    onClick = { onSelect(index) },
                    icon = { Icon(imageVector = item.icon, contentDescription = null, modifier = iconSize) },
                    label = { BottomBarLabel(text = item.label, items = items, selected = isSelected, minLines = 2) },
                    colors =
                        NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onPrimaryContainer,
                            selectedTextColor = colors.onSurface,
                            indicatorColor = colors.primaryContainer,
                            unselectedIconColor = colors.onSurfaceVariant,
                            unselectedTextColor = colors.onSurfaceVariant,
                        ),
                )
            }
        }
    }
}

/**
 * Pasek nawigacji z boku ekranu w oknie o szerokości co najmniej 600 dp (wymagania wspólne): te same
 * pozycje [items], napisy, kolejność i tokeny co [BottomBar], od góry, z krawędzią po stronie treści. Nie zabiera
 * wysokości okna i nigdy się nie chowa. TalkBack czyta napis, rolę karty i stan wybrany.
 *
 * Reguła 8: stała szerokość pozycji jak w pasku dolnym w oknie 360 dp (80 dp), ten sam rozmiar napisów, 2 wiersze,
 * [Odstepy.s] od sąsiada i krawędzi. Gdy pozycje nie mieszczą się w wysokości okna, pasek się przewija.
 *
 * Wymagania: NFR-52, NFR-18, NFR-22
 */
@Composable
public fun SideBar(items: BottomBarItems, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val iconSize = Modifier.size(Ikony.rozmiar)
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
    Row(modifier = modifier.background(colors.surfaceContainerLow)) {
        Column(
            modifier =
                Modifier
                    .windowInsetsPadding(insets)
                    .verticalScroll(rememberScrollState())
                    .padding(Odstepy.s)
                    .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(Odstepy.s),
        ) {
            items.entries.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                NavigationRailItem(
                    modifier =
                        Modifier.width(SideBarItemWidth).focusRing(colors.primary, MaterialTheme.shapes.medium),
                    selected = isSelected,
                    onClick = { onSelect(index) },
                    icon = { Icon(imageVector = item.icon, contentDescription = null, modifier = iconSize) },
                    label = { BottomBarLabel(text = item.label, items = items, selected = isSelected) },
                    colors =
                        NavigationRailItemDefaults.colors(
                            selectedIconColor = colors.onPrimaryContainer,
                            selectedTextColor = colors.onSurface,
                            indicatorColor = colors.primaryContainer,
                            unselectedIconColor = colors.onSurfaceVariant,
                            unselectedTextColor = colors.onSurfaceVariant,
                        ),
                )
            }
        }
        VerticalDivider(thickness = Obramowania.ramka, color = colors.outlineVariant)
    }
}

internal fun keepShortWordsWithNext(text: String): String = text.replace(ShortWordBeforeSpace, "\u00A0")

@Composable
private fun BottomBarLabel(text: String, items: BottomBarItems, selected: Boolean, minLines: Int = 1) {
    val style = MaterialTheme.typography.labelMedium
    BoxWithConstraints {
        val fontSize = sharedLabelSize(items, style.copy(fontWeight = Typografia.wyroznienieWaga), constraints.maxWidth)
        Text(
            text = text,
            style = style.copy(fontSize = fontSize, lineHeight = (style.lineHeight.value / style.fontSize.value).em),
            fontWeight = if (selected) Typografia.wyroznienieWaga else null,
            textAlign = TextAlign.Center,
            minLines = minLines,
            maxLines = 2,
        )
    }
}

@Composable
private fun sharedLabelSize(items: BottomBarItems, style: TextStyle, maxWidth: Int): TextUnit {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    return remember(items, style, maxWidth, density) {
        with(density) {
            val fullPx = style.fontSize.toPx()
            val minPx = minOf(a = fullPx, b = style.fontSize.value * density.density * LABEL_MIN_GROWTH_AT_LARGE_FONT)
            val widest = items.entries.flatMap { it.label.split(' ') }.maxOf { measurer.measure(it, style).size.width }
            val fitPx = if (widest > maxWidth) fullPx * maxWidth / widest else fullPx
            fitPx.coerceIn(minimumValue = minPx, maximumValue = fullPx).toSp()
        }
    }
}
