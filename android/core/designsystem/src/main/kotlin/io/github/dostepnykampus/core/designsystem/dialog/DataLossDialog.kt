/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction

/**
 * Napisy okna [DataLossDialog].
 *
 * @property question pytanie, np. „Wyjść bez zapisu?”
 * @property text co przepadnie po wyjściu
 * @property leave przycisk wyjścia, po którym dane przepadają
 * @property stay przycisk powrotu do wpisanych danych
 */
@Immutable
public data class DataLossTexts(val question: String, val text: String, val leave: String, val stay: String)

/**
 * Okno pytania przed czynnością, po której wpisane dane przepadają (typ „Okno dialogowe”, reguła N6). Pytanie, opis
 * i dwa przyciski tej samej wielkości jeden pod drugim, wyjście wyżej. Okno przewija tekst razem z przyciskami.
 * „Wstecz” i dotknięcie poza oknem zostawiają dane ([onStay]). Pytanie nie ma limitu czasu.
 *
 * Wymagania: US7.4, NFR-20, NFR-23
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun DataLossDialog(texts: DataLossTexts, onLeave: () -> Unit, onStay: () -> Unit) {
    BasicAlertDialog(onDismissRequest = onStay) {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(Odstepy.l),
                verticalArrangement = Arrangement.spacedBy(Odstepy.m),
            ) {
                Text(
                    text = texts.question,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                )
                Text(
                    text = texts.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlertDialogDefaults.textContentColor,
                )
                DialogChoice(text = texts.leave, onClick = onLeave)
                DialogChoice(text = texts.stay, onClick = onStay)
            }
        }
    }
}

@Composable
private fun DialogChoice(text: String, onClick: () -> Unit) {
    OutlinedAction(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.przycisk)) {
        Text(text = text, textAlign = TextAlign.Center)
    }
}
