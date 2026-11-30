/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.designsystem.status

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** Linia „Bez internetu” z dniem pobrania danych z serwera. Wymagania: US9.1, NFR-10 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class OfflineLineTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Wiersz: dane pobrane 27.10.2026 przed północą czasu Wrocławia → „dane z 27.10.2026”. Wymagania: NFR-10 */
    @Test
    fun showsDownloadDay() {
        compose.setContent {
            DostepnyKampusTheme { OfflineLine(syncedAt = Instant.parse("2026-10-27T22:30:00Z")) }
        }
        compose.onNodeWithText("Bez internetu · dane z 27.10.2026").assertIsDisplayed()
    }

    /** Wiersz: Zbierający po wysyłce 30.11.2026 o 10:15 czasu Wrocławia → „Ostatnia synchronizacja”. */
    @Test
    fun showsCollectorSyncMoment() {
        compose.setContent {
            DostepnyKampusTheme {
                OfflineLine(syncedAt = null, lastSyncedAt = Instant.parse("2026-11-30T09:15:00Z"))
            }
        }
        compose.onNodeWithText("Bez internetu · Ostatnia synchronizacja: 30.11.2026, 10:15").assertIsDisplayed()
    }
}
