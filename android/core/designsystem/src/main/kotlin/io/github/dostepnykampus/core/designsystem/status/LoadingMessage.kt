/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.layout.readingLineWidth

/**
 * Stan wczytywania ekranu: wskaźnik postępu i napis [text], który TalkBack ogłasza bez przerywania osoby. Wiersz
 * napisu ma najwyżej 35 em tekstu podstawowego także w ramce na całą szerokość okna.
 *
 * Wymagania: NFR-18, NFR-20, NFR-51
 */
@Composable
public fun LoadingMessage(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.readingLineWidth().padding(Odstepy.m),
        verticalArrangement = Arrangement.spacedBy(Odstepy.s),
    ) {
        CircularProgressIndicator()
        Text(
            text = text,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
