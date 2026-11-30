/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.os.Bundle
import android.os.Trace
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.components.ActivityComponent
import io.github.dostepnykampus.core.data.account.AccountSession
import io.github.dostepnykampus.core.data.account.RoleProvider
import io.github.dostepnykampus.core.data.map.MapListChoice
import io.github.dostepnykampus.core.data.submission.sync.SubmissionQueue
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.capture.photo.photoDir
import io.github.dostepnykampus.feature.help.FirstLaunchViewModel
import kotlinx.coroutines.launch

/**
 * Jedyna aktywność aplikacji, rysowana od krawędzi do krawędzi. Po odczycie, czy to pierwsze uruchomienie
 * ([FirstLaunchViewModel]), pokazuje oboczkę [AppShell] i zapamiętuje, że instrukcja została zamknięta. Konto i role
 * bierze z grafu Hilt ([MainActivityEntryPoint]).
 *
 * Wymagania: US5.1
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val firstLaunch: FirstLaunchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        Trace.beginSection("MainActivity.onCreate")
        try {
            super.onCreate(savedInstanceState)
            enableEdgeToEdge()
            setShell()
        } finally {
            Trace.endSection()
        }
    }

    private fun setShell() {
        val graph = EntryPointAccessors.fromActivity<MainActivityEntryPoint>(this)
        val onChooseMap: () -> Unit = { lifecycleScope.launch { graph.mapListChoice().choose(isList = false) } }
        setContent {
            DostepnyKampusTheme {
                val isFirst by firstLaunch.firstLaunchState.collectAsStateWithLifecycle()
                val queue = graph.submissionQueue()
                val isQueueWaiting by queue.loginExpired.collectAsStateWithLifecycle()
                val isRejected by graph.accountSession().loginExpired.collectAsStateWithLifecycle()
                LoginExpiredGate(isExpired = isQueueWaiting || isRejected) {
                    isFirst?.let { first ->
                        AppShell(
                            firstLaunch = first,
                            roles = graph.roles(),
                            onFirstHelpLeft = firstLaunch::markHelpSeen,
                            onChooseMap = onChooseMap,
                            onRestore = { kept -> lifecycleScope.launch { deleteOrphanPhotos(queue, kept) } },
                        )
                    }
                }
            }
        }
    }
}

internal suspend fun MainActivity.deleteOrphanPhotos(queue: SubmissionQueue, kept: Set<String>) {
    queue.deleteOrphanPhotos(dir = { photoDir(filesDir) }, kept = kept)
}

/**
 * Zależności [MainActivity] z grafu Hilt. Hilt nie wstrzykuje aktywności przez konstruktor, a punkt wejścia daje je
 * bez pól `lateinit`.
 */
@EntryPoint
@InstallIn(ActivityComponent::class)
interface MainActivityEntryPoint {
    /** Konto i role osoby. Wymagania: US14.1 */
    fun roles(): RoleProvider

    /** Widok V1, mapa albo lista. Wymagania: NFR-19 */
    fun mapListChoice(): MapListChoice

    /** Kolejka zgłoszeń: prośba o logowanie po 401 i wznowienie po zalogowaniu. Wymagania: BR-26 */
    fun submissionQueue(): SubmissionQueue

    /** Sesja konta: prośba o logowanie po odmowie 401 z dowolnej operacji. Wymagania: BR-26, US14.4 */
    fun accountSession(): AccountSession
}
