/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.content.ComponentName
import android.content.pm.ActivityInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Konfiguracja [MainActivity] w manifeście: obrót i zmiana rozmiaru okna nie odtwarzają aktywności,
 * a zmiana skali czcionki nadal tworzy ją od nowa.
 *
 * Wymagania: NFR-51, NFR-53
 */
@RunWith(RobolectricTestRunner::class)
class MainActivityConfigTest {
    /** Manifest deklaruje obsługę obrotu i rozmiaru okna bez fontScale. */
    @Test
    fun handlesRotationNotFontScale() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val component = ComponentName(context, MainActivity::class.java)
        val flags = context.packageManager.getActivityInfo(component, 0).configChanges
        val required =
            ActivityInfo.CONFIG_ORIENTATION or
                ActivityInfo.CONFIG_SCREEN_SIZE or
                ActivityInfo.CONFIG_SCREEN_LAYOUT or
                ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE
        assertEquals("MainActivity obsługuje obrót i zmianę rozmiaru okna", required, flags and required)
        assertTrue(
            "Zmiana rozmiaru czcionki nie jest w configChanges",
            (flags and ActivityInfo.CONFIG_FONT_SCALE) == 0,
        )
    }
}
