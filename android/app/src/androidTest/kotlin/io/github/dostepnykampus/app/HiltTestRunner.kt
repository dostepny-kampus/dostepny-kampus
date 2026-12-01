/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import androidx.work.Configuration
import dagger.hilt.android.testing.CustomTestApplication
import timber.log.Timber

/**
 * Uruchamia testy na urządzeniu w aplikacji testowej Hilt, więc graf testu może podmienić moduły aplikacji, np. sieć
 * na [NoServerNetworkModule].
 */
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, OnDemandWorkTestApp_Application::class.java.name, context)
}

/**
 * Baza aplikacji testowej z WorkManagerem na żądanie, jak w aplikacji: manifest nie inicjalizuje go przy starcie.
 * Dziennik Timber idzie do logcat jak w wersji debug aplikacji, np. wiersze sterownika kamery.
 *
 * Wymagania: NFR-10
 */
open class OnDemandWorkApplication :
    Application(),
    Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
    }
}

/** Aplikacja testowa Hilt na bazie [OnDemandWorkApplication]. */
@CustomTestApplication(OnDemandWorkApplication::class)
interface OnDemandWorkTestApp
