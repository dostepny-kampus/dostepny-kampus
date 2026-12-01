/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.text.SectionTitle

/**
 * Grupa na arkuszu, np. „Wejścia” albo „Bariery w budynku”: nagłówek grupy i kontener z jej treścią.
 *
 * Tokeny: odstęp [Odstepy.l] nad nagłówkiem, nagłówek `titleLarge` w kolorze `onSurface`, oznaczony dla
 * TalkBack jako nagłówek, pod nim [GroupFrame]. Treść [content] układa się w kolumnie.
 */
@Composable
public fun GroupContainer(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.padding(top = Odstepy.l)) {
        SectionTitle(
            text = title,
            modifier = Modifier.padding(bottom = Odstepy.s),
            color = MaterialTheme.colorScheme.onSurface,
        )
        GroupFrame(content = content)
    }
}

/**
 * Linia między pozycjami listy w [GroupFrame], np. wejściami; [modifier] dla położenia linii.
 *
 * Tokeny: odstęp [Odstepy.s] nad i pod linią, kolor `outlineVariant`.
 */
@Composable
public fun GroupItemDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier.padding(vertical = Odstepy.s), color = MaterialTheme.colorScheme.outlineVariant)
}

/**
 * Kontener treści grupy bez nagłówka, np. lista rozwinięta pod przyciskiem: taki sam jak w [GroupContainer].
 *
 * Tokeny: powierzchnia karty z ramką ([CardSurface]), wcięcie treści [Odstepy.m] w poziomie i [Odstepy.s]
 * w pionie. Treść [content] układa się w kolumnie.
 */
@Composable
public fun GroupFrame(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    CardSurface(isFramed = true, modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = Odstepy.m, vertical = Odstepy.s), content = content)
    }
}
