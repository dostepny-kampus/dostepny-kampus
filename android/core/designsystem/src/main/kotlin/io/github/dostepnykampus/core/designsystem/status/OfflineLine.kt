/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.R
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.icon.pathIcon
import io.github.dostepnykampus.core.designsystem.time.campusDay
import io.github.dostepnykampus.core.designsystem.time.campusMoment
import java.time.Instant

/**
 * Ikona braku sieci: fale Wi-Fi z ukośną kreską z Material Icons, siatka 24 × 24.
 */
public val NoInternetIcon: ImageVector =
    pathIcon(
        "M21 11l2-2c-3.73-3.73-8.87-5.15-13.7-4.31l2.58 2.58c3.3-.02 6.61 1.22 9.12 3.73zm-2 2c-1.08-1.08-2.36-1.85" +
            "-3.72-2.33l3.02 3.02.7-.69zM9 17l3 3 3-3c-1.65-1.66-4.34-1.66-6 0zM3.41 1.64L2 3.05 5.05 6.1C3.59 6.83 " +
            "2.22 7.79 1 9l2 2c1.23-1.23 2.65-2.16 4.17-2.78l2.24 2.24C7.79 10.89 6.27 11.74 5 13l2 2c1.35-1.35 3.11" +
            "-2.04 4.89-2.06l7.08 7.07 1.41-1.41L3.41 1.64z",
    )

/**
 * Wskaźnik braku sieci: jedna linia z ikoną i napisem „Bez internetu” na całą szerokość, pod górą ekranu
 * (PW-4). Ta sama linia stoi na każdym ekranie, także nad komunikatem o czynności, która wymaga internetu.
 * Gdy ekran ma dane pobrane z serwera, linia ma dopisek „dane z …” z dniem
 * pobrania najstarszych z nich; przy samych danych z pakietu aplikacji daty nie ma. Zbierający widzi zamiast tego
 * „Ostatnia synchronizacja: …” z dniem i godziną ostatniej wysyłki, która doszła do końca kolejki. Linia
 * pojawia się sama, więc TalkBack czyta ją jako komunikat stanu
 * (WCAG 4.1.3).
 *
 * Wymagania: US9.1, NFR-10, NFR-21, NFR-15
 *
 * @param syncedAt chwila pobrania najstarszych danych z serwera na ekranie; `null` dla danych z pakietu aplikacji
 * @param modifier położenie linii wyznacza wołający
 * @param lastSyncedAt chwila ostatniej pełnej wysyłki kolejki Zbierającego; gdy jest, zastępuje „dane z …”
 */
@Composable
public fun OfflineLine(syncedAt: Instant?, modifier: Modifier = Modifier, lastSyncedAt: Instant? = null) {
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column {
            Row(
                modifier = Modifier.windowInsetsPadding(insets).padding(horizontal = Odstepy.m, vertical = Odstepy.s),
                horizontalArrangement = Arrangement.spacedBy(Odstepy.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(NoInternetIcon, contentDescription = null)
                Text(
                    text = offlineText(syncedAt = syncedAt, lastSyncedAt = lastSyncedAt),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = Typografia.wyroznienieWaga,
                )
            }
            HorizontalDivider(thickness = Obramowania.ramka, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun offlineText(syncedAt: Instant?, lastSyncedAt: Instant?): String =
    when {
        lastSyncedAt != null -> stringResource(R.string.bez_internetu_synchronizacja, campusMoment(lastSyncedAt))
        syncedAt != null -> stringResource(R.string.bez_internetu_dane_z, campusDay(syncedAt))
        else -> stringResource(R.string.bez_internetu)
    }
