/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.dialog.DataLossDialog
import io.github.dostepnykampus.core.designsystem.dialog.DataLossTexts
import io.github.dostepnykampus.feature.capture.R

/**
 * V4, pytanie przed usunięciem zrobionego zdjęcia w oknie [DataLossDialog], jak „Wyjść bez zapisu?” na C2. Zdjęcie
 * widać pod oknem; oba przyciski tej samej wielkości, bez limitu czasu.
 *
 * Wymagania: US4.8, UC7, NFR-23
 *
 * @param onLeave „Tak, zrezygnuj”: zdjęcie znika, a zgłoszenie nie powstaje
 * @param onStay „Wróć do zdjęcia”: zdjęcie i grupa zostają
 */
@Composable
internal fun QuickLeaveQuestion(onLeave: () -> Unit, onStay: () -> Unit) {
    val texts =
        DataLossTexts(
            question = stringResource(R.string.szybkie_rezygnacja_pytanie),
            text = stringResource(R.string.szybkie_rezygnacja),
            leave = stringResource(R.string.szybkie_tak_zrezygnuj),
            stay = stringResource(R.string.szybkie_wroc_do_zdjecia),
        )
    DataLossDialog(texts = texts, onLeave = onLeave, onStay = onStay)
}
