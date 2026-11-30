/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.status

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.R
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.layout.readingLineWidth

/**
 * Stan wspólny ekranu roli pracowniczej, który potrzebuje serwera.
 *
 * Wymagania: NFR-50, US14.1
 */
public enum class StaffProblem(
    @param:StringRes internal val message: Int,
    @param:StringRes internal val action: Int,
    @param:StringRes internal val headline: Int? = null,
) {
    /** Brak sieci; czynność ponawia żądanie. */
    OFFLINE(R.string.praca_wymaga_internetu, R.string.sprobuj_ponownie, R.string.bez_internetu),

    /** Błąd serwera; czynność ponawia żądanie. */
    SERVER(R.string.praca_blad_serwera, R.string.sprobuj_ponownie),

    /** Rolę odebrano w trakcie pracy; czynność wraca do mapy. */
    FORBIDDEN(R.string.praca_brak_uprawnien, R.string.praca_wroc_do_mapy),
}

/**
 * Stan wspólny [problem]: nagłówek przy braku sieci, komunikat ogłaszany TalkBackowi bez przerywania osoby
 * i kompaktowy przycisk obrysowany czynności. Wiersz komunikatu ma najwyżej 35 em tekstu podstawowego także w ramce
 * na całą szerokość okna.
 *
 * Tokeny: wcięcie [Odstepy.m], odstęp [Odstepy.s], nagłówek `titleMedium`, komunikat `bodyLarge`.
 *
 * @param problem rodzaj stanu
 * @param onAction „Spróbuj ponownie” albo „Wróć do mapy”
 * @param modifier wymiary nadane przez ekran
 */
@Composable
public fun StaffProblemMessage(problem: StaffProblem, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.readingLineWidth().padding(Odstepy.m),
        verticalArrangement = Arrangement.spacedBy(Odstepy.s),
    ) {
        problem.headline?.let { headline ->
            Text(
                text = stringResource(headline),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = stringResource(problem.message),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedAction(onClick = onAction) { Text(stringResource(problem.action)) }
    }
}
