/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.focus.focusRing
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit

/**
 * Nagłówek arkusza albo panelu na mapie: treść [content] obok obrysowanego „Zamknij”, które wywołuje [onClose]
 * (brak przycisku przy `null`). Przy dużej czcionce „Zamknij” stoi nad treścią, żeby treść miała całą szerokość
 * arkusza.
 *
 * Wymagania: NFR-17, NFR-18, NFR-20, NFR-53
 */
@Composable
internal fun MapSheetHeader(
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    back: SheetBack? = null,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScope.() -> Unit,
) {
    val isLarge = currentLayoutFit().isLargeText
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        if (isLarge && onClose != null) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                SheetCloseButton(onClose = onClose, back = back)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Odstepy.s), verticalAlignment = verticalAlignment) {
            content()
            if (!isLarge && onClose != null) SheetCloseButton(onClose = onClose, back = back)
        }
    }
}

/**
 * Nagłówek arkusza na mapie: treść [content], np. znak, przed tytułem [title] i obrysowany „Zamknij”, który wywołuje
 * [onClose]. Tytuł dostaje fokus po otwarciu arkusza. Przy dużej czcionce „Zamknij” stoi nad tytułem, żeby
 * tytuł miał całą szerokość arkusza.
 *
 * Wymagania: NFR-17, NFR-18, NFR-20, NFR-53
 *
 * @param title tytuł arkusza, nagłówek dla TalkBack
 * @param onClose zamyka arkusz
 * @param modifier modyfikator zewnętrzny nagłówka
 * @param back powrót w miejscu „Zamknij”, gdy arkusz otwarto z innego arkusza; `null` daje „Zamknij”
 * @param titleStyle styl tekstu tytułu
 * @param titleWeight pogrubienie tytułu; `null` zostawia wagę ze stylu
 * @param content treść przed tytułem, np. znak; domyślnie pusta
 */
@Composable
internal fun MapSheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    back: SheetBack? = null,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    titleWeight: FontWeight? = Typografia.wyroznienieWaga,
    content: @Composable RowScope.() -> Unit = {},
) {
    val header = remember { FocusRequester() }
    LaunchedEffect(header) { withFrameMillis { header.requestFocus() } }
    MapSheetHeader(onClose = onClose, modifier = modifier, back = back) {
        content()
        Text(
            text = title,
            modifier =
                Modifier
                    .weight(1f)
                    .focusRing(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                    .focusRequester(header)
                    .focusable()
                    .semantics { heading() },
            style = titleStyle.copy(hyphens = Hyphens.Auto),
            fontWeight = titleWeight,
        )
    }
}
