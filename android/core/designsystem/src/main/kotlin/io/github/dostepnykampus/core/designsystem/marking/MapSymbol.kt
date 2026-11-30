/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.marking

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.unit.Dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.iconSizeLikeText
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.room.RoomCategory

/**
 * Znak z mapy pokazany w treści ekranu przez [MapSymbolIcon].
 *
 * Wymagania: NFR-21
 */
@Immutable
public sealed interface MapSymbol {
    /** Znak oznaczenia wejścia [marking]. */
    public data class Entrance(val marking: EntranceMarking) : MapSymbol

    /** Znak grupy funkcji planu piętra [category]: winda, toaleta dostosowana albo schody. */
    public data class Plan(val category: RoomCategory) : MapSymbol
}

/**
 * Znak z mapy [symbol] w treści ekranu, rysowany wektorowo tymi samymi kształtami i barwami co warstwa mapy.
 * Domyślnie rośnie z czcionką jak tekst; [size] daje stały rozmiar, np. `ikony.znak_mapy` w arkuszu wejścia.
 * Znak nie ma nazwy dla czytnika ekranu: czytany jest napis obok.
 *
 * Wymagania: NFR-21, NFR-16, US2.1, US16.1
 *
 * @param symbol znak do narysowania
 * @param modifier modyfikator zewnętrzny
 * @param size bok znaku
 */
@Composable
public fun MapSymbolIcon(symbol: MapSymbol, modifier: Modifier = Modifier, size: Dp = iconSizeLikeText()) {
    val colors = DostepnyKampusTheme.mapColors
    Spacer(
        modifier =
            modifier.size(size).drawWithCache {
                when (symbol) {
                    is MapSymbol.Entrance -> {
                        val paths = symbol.marking.paths()
                        onDrawBehind { drawMapMarking(marking = symbol.marking, paths = paths, colors = colors) }
                    }

                    is MapSymbol.Plan -> {
                        onDrawBehind { drawPlanSign(category = symbol.category, colors = colors) }
                    }
                }
            },
    )
}
