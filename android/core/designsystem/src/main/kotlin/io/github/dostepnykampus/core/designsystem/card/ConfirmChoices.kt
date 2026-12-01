/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.dostepnykampus.core.designsystem.CeleDotyku

/**
 * Przyciski potwierdzenia w treści ekranu, pod pytaniem w karcie albo panelu (nie w oknie dialogowym): dwa
 * obrysowane przyciski tej samej wielkości na całą szerokość, jeden pod drugim, potwierdzenie wyżej. Żaden nie jest
 * wypełniony, bo żaden nie jest czynnością główną ekranu i nie podsuwa odpowiedzi.
 *
 * Wymagania: NFR-17, NFR-23
 *
 * @param confirm napis czynności, o którą ekran pyta, np. „Cofnij znacznik”
 * @param keep napis rezygnacji, np. „Zostaw znacznik”
 * @param onConfirm potwierdzenie
 * @param onKeep rezygnacja
 * @param modifier modyfikator zewnętrzny
 */
@Composable
public fun ConfirmChoices(
    confirm: String,
    keep: String,
    onConfirm: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CeleDotyku.odstep)) {
        ConfirmButton(text = confirm, onClick = onConfirm)
        ConfirmButton(text = keep, onClick = onKeep)
    }
}

@Composable
private fun ConfirmButton(text: String, onClick: () -> Unit) {
    OutlinedAction(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.przycisk)) {
        Text(text = text, textAlign = TextAlign.Center)
    }
}
