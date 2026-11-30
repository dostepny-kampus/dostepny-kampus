/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.choice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.focus.focusRing

/**
 * Karta wyboru jednej opcji z grupy: kółko wyboru i [title] w wierszu co [Odstepy.s], pod nimi [details], wcięcie
 * [Odstepy.m]. TalkBack czyta całą kartę jako przycisk opcji ze stanem [isChosen]. Wybraną opcję znaczy kółko
 * i ramka [Obramowania.wybrane], nie sam kolor. Przy [isError] ramka ma kolor `error`, gdy wyboru brakuje przy
 * czynności. Grupę opcji z `selectableGroup()` buduje wołający. Tekst w [title] dostaje styl `titleMedium`
 * (pogrubiony), więc tytuł opcji wygląda tak samo na każdym ekranie, a wołający nie ustawia go sam.
 *
 * Wymagania: NFR-16, NFR-17, NFR-18, NFR-21, NFR-20
 */
@Composable
public fun ChoiceOption(
    isChosen: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    details: @Composable ColumnScope.() -> Unit = {},
    title: @Composable RowScope.() -> Unit,
) {
    val shape = CardDefaults.outlinedShape
    OutlinedCard(
        modifier =
            modifier
                .fillMaxWidth()
                .focusRing(MaterialTheme.colorScheme.primary, shape)
                .selectable(selected = isChosen, role = Role.RadioButton, onClick = onChoose),
        shape = shape,
        border =
            BorderStroke(
                width = if (isChosen) Obramowania.wybrane else Obramowania.ramka,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
            ),
    ) {
        Column(modifier = Modifier.padding(Odstepy.m)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
            ) {
                RadioButton(selected = isChosen, onClick = null)
                ProvideTextStyle(MaterialTheme.typography.titleMedium) { title() }
            }
            details()
        }
    }
}
