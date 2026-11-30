/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.marking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.R
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.choice.ChoiceOption
import io.github.dostepnykampus.core.designsystem.text.SectionTitle
import io.github.dostepnykampus.core.model.submission.Severity

/** Znacznik testowy znaku uciążliwości przy wartości wyboru „Uciążliwość”. */
public const val SEVERITY_SIGN_TAG: String = "znak-uciazliwosci"

/**
 * „Uciążliwość”: nagłówek, podpowiedź i trzy wybory z opisem, oceniane dla osoby, dla której bariera jest
 * najtrudniejsza.
 *
 * Wymagania: US7.1, US10.3
 *
 * @param severity wybrana uciążliwość albo `null`
 * @param onPick wybór uciążliwości
 * @param modifier położenie wyboru wyznacza wołający
 * @param isError ramki wyborów w kolorze błędu, gdy uciążliwości brakuje przy czynności
 */
@Composable
public fun SeverityChoice(
    severity: Severity?,
    onPick: (Severity) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    Column(modifier = modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        SectionTitle(stringResource(R.string.wybor_uciazliwosc))
        Text(stringResource(R.string.wybor_uciazliwosc_podpowiedz))
        Severity.entries.forEach { option ->
            SeverityOption(option = option, isChosen = option == severity, isError = isError, onPick = onPick)
        }
    }
}

@Composable
private fun SeverityOption(option: Severity, isChosen: Boolean, isError: Boolean, onPick: (Severity) -> Unit) {
    ChoiceOption(
        isChosen = isChosen,
        onChoose = { onPick(option) },
        isError = isError,
        details = { Text(stringResource(option.descriptionRes())) },
    ) {
        SeverityIcon(severity = option, modifier = Modifier.testTag(SEVERITY_SIGN_TAG))
        Text(text = stringResource(option.nameRes()), fontWeight = Typografia.wyroznienieWaga)
    }
}
