/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.startup.InitializationProvider
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.dostepnykampus.core.data.submission.sync.SubmissionSyncScheduler
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.Executor

/**
 * Start aplikacji planuje wysyłkę kolejki zgłoszeń z poprzedniego procesu. `SYNC_WORK` to nazwa zadania
 * z `SubmissionSyncScheduler` w `core:data`.
 *
 * Wymagania: NFR-6
 */
@RunWith(RobolectricTestRunner::class)
class SubmissionSyncAtStartTest {
    private val app = RuntimeEnvironment.getApplication()

    @Before
    fun workManager() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
    }

    @After
    fun closeWorkDatabase() {
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    /** Wiersz: start aplikacji planuje wysyłkę, która czeka na internet. Wymagania: NFR-6 */
    @Test
    fun waitsForNetworkAtStart() {
        SubmissionSyncInitializer(DIRECT).create(app)
        val work = syncWork().single()
        assertEquals(WorkInfo.State.ENQUEUED, work.state)
        assertEquals(NetworkType.CONNECTED, work.constraints.requiredNetworkType)
    }

    /** Wiersz: drugi start w tym samym oknie nie dubluje zadania. Wymagania: NFR-6 */
    @Test
    fun keepsOneWorkOnSecondStart() {
        SubmissionSyncInitializer(DIRECT).create(app)
        SubmissionSyncInitializer(DIRECT).create(app)
        assertEquals(1, syncWork().size)
    }

    /**
     * Wiersz: planowanie po zapisie nie przepada przy zadaniu w kolejce WorkManagera: dochodzi po nim,
     * więc zadanie, które czytało kolejkę przed zapisem, nie zostawia zgłoszenia do kolejnego startu.
     *
     * Wymagania: NFR-6
     */
    @Test
    fun appendsWorkOnSave() {
        val scheduler = SubmissionSyncScheduler(app)
        scheduler.schedule()
        scheduler.scheduleAfterSave()
        val states = syncWork().map { it.state }.toSet()
        assertEquals(2, syncWork().size)
        assertEquals(setOf(WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED), states)
    }

    /**
     * Wiersz: inicjalizator nie planuje wysyłki na wątku, który go woła (przy starcie: wątek główny); robi to dopiero
     * zadanie oddane wykonawcy w tle. Wymagania: NFR-6, NFR-10
     */
    @Test
    fun schedulesOutsideCallingThread() {
        val handed = mutableListOf<Runnable>()
        SubmissionSyncInitializer { handed += it }.create(app)
        val before = syncWork().size
        handed.forEach(Runnable::run)
        assertEquals(listOf(0, 1), listOf(before, syncWork().size))
    }

    /**
     * Wiersz: WorkManager startuje na żądanie z konfiguracji aplikacji, a nie z `androidx.startup` na wątku głównym.
     * Wymagania: NFR-10
     */
    @Test
    fun startsWorkManagerOnDemand() {
        val provider =
            app.packageManager.getProviderInfo(
                ComponentName(app, InitializationProvider::class.java),
                PackageManager.GET_META_DATA,
            )
        val onDemand = listOf(provider.metaData.containsKey(WORK_MANAGER_INITIALIZER), app is Configuration.Provider)
        assertEquals(listOf(false, true), onDemand)
    }

    /** Wiersz: inicjalizator jest w manifeście, więc system woła go przy starcie procesu. Wymagania: NFR-6 */
    @Test
    fun listsInitializerInManifest() {
        val provider =
            app.packageManager.getProviderInfo(
                ComponentName(app, InitializationProvider::class.java),
                PackageManager.GET_META_DATA,
            )
        assertEquals("androidx.startup", provider.metaData.getString(SubmissionSyncInitializer::class.java.name))
    }

    private fun syncWork(): List<WorkInfo> =
        WorkManager
            .getInstance(app)
            .getWorkInfosForUniqueWork(SYNC_WORK)
            .get()
}

private const val SYNC_WORK = "wysylka-zgloszen"
private const val WORK_MANAGER_INITIALIZER = "androidx.work.WorkManagerInitializer"
private val DIRECT = Executor { it.run() }
