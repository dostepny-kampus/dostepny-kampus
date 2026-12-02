/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.overlay

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.map.R

/**
 * Przycisk „ⓘ” mapy, a nad nim, gdy [isOpen], panel [panel] ekranu, np. legenda ze źródłami danych. Systemowe
 * „Wstecz” przy otwartym panelu zamyka go i zostawia mapę. Bez [panel] panel stoi poza przyciskiem, np. w miejscu
 * arkusza z boku mapy.
 *
 * Wymagania: NFR-17, NFR-18, NFR-37
 *
 * @param isOpen czy panel jest otwarty
 * @param onOpenChange dotknięcie przycisku albo zamknięcie panelu
 * @param modifier położenie na mapie
 * @param panel panel nad przyciskiem z modyfikatorem wysokości i odstępu od przycisku
 */
@Composable
public fun MapInfoButton(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    panel: (@Composable (Modifier) -> Unit)? = null,
) {
    BackHandler(enabled = isOpen) { onOpenChange(false) }
    Column(modifier.padding(horizontal = Odstepy.s), horizontalAlignment = Alignment.End) {
        if (isOpen && panel != null) {
            panel(Modifier.weight(weight = 1f, fill = false).padding(bottom = Odstepy.s))
        }
        MapButton(
            name = R.string.mapa_informacje,
            icon = MapControlIcons.Info,
            onClick = { onOpenChange(!isOpen) },
            isActive = isOpen,
        )
    }
}
