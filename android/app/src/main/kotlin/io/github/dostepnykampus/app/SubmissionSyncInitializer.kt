/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.content.Context
import androidx.startup.Initializer
import io.github.dostepnykampus.core.data.submission.sync.SubmissionSyncScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import java.util.concurrent.Executor

/**
 * Planuje wysyłkę kolejki zgłoszeń przy starcie procesu, więc zgłoszenia zapisane przed zamknięciem aplikacji
 * wysyłają się po powrocie sieci bez czekania na nowe zgłoszenie. Uruchamia go `androidx.startup` z manifestu na
 * wątku głównym, więc samo planowanie (z pierwszym uruchomieniem WorkManagera) oddaje wykonawcy [background];
 * Robolectric nie tworzy dostawców z manifestu, więc testy ekranów go nie wołają.
 *
 * Wymagania: NFR-6, NFR-10
 *
 * @param background wykonawca planowania poza wątkiem wołającym
 */
class SubmissionSyncInitializer(private val background: Executor = Dispatchers.Default.asExecutor()) :
    Initializer<SubmissionSyncScheduler> {
    override fun create(context: Context): SubmissionSyncScheduler =
        SubmissionSyncScheduler(context).also { scheduler -> background.execute(scheduler::schedule) }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
