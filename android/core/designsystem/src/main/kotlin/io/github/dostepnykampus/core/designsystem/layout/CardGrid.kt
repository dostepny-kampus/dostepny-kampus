/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.github.dostepnykampus.core.designsystem.Odstepy

internal const val CARD_EMS = 20.5f

/**
 * Lista kart w kolumnach o szerokości co najmniej 20,5 em tekstu podstawowego (328 dp przy zwykłej czcionce): w wąskim
 * oknie i przy dużej czcionce jedna kolumna, w szerokim tyle, ile się mieści. Każda kolejna karta staje w krótszej
 * kolumnie, przy równej wysokości w lewej; kolejność czytania to kolejność [content]. Pozycja przewijania przetrwa
 * obrót i powrót na ekran, a zmiana [scrollKey] wraca na początek listy; [state] z zewnątrz trzyma ją wywołujący.
 *
 * Wymagania: NFR-51, NFR-22, NFR-19
 *
 * @param modifier wymiary listy
 * @param scrollKey wartość, której zmiana przewija listę na początek; `null`, gdy lista zawsze zachowuje pozycję
 * @param spacing odstęp między kartami w kolumnie i między kolumnami
 * @param state pozycja przewijania; domyślnie zapisywana tutaj i zerowana zmianą [scrollKey]
 * @param contentPadding odstęp treści od krawędzi listy
 * @param content karty i nagłówki sekcji z [cardSection]
 */
@Composable
public fun CardGrid(
    modifier: Modifier = Modifier,
    scrollKey: Any? = null,
    spacing: Dp = Odstepy.s,
    state: LazyStaggeredGridState =
        rememberSaveable(scrollKey, saver = LazyStaggeredGridState.Saver) { LazyStaggeredGridState() },
    contentPadding: PaddingValues = PaddingValues(Odstepy.m),
    content: LazyStaggeredGridScope.() -> Unit,
) {
    val column = with(LocalDensity.current) { ReadingText.toDp() * CARD_EMS }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(column),
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
        verticalItemSpacing = spacing,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/**
 * Nagłówek sekcji [CardGrid] na całą szerokość listy; karty po nim zaczynają się pod nim.
 *
 * Wymagania: NFR-51, US1.8
 *
 * @param key klucz nagłówka, inny niż klucze kart
 * @param content treść nagłówka
 */
public fun LazyStaggeredGridScope.cardSection(key: Any, content: @Composable () -> Unit) {
    item(key = key, span = StaggeredGridItemSpan.FullLine) { content() }
}
