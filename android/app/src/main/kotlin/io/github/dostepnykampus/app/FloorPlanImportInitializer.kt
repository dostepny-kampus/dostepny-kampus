/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.content.Context
import androidx.startup.Initializer
import io.github.dostepnykampus.core.data.room.scheduleFloorPlanImport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import java.util.concurrent.Executor

/**
 * Planuje import planów podczas startu; samo planowanie (z pierwszym uruchomieniem WorkManagera) oddaje wykonawcy
 * [background], a nie wątkowi głównemu, na którym woła go `androidx.startup`.
 *
 * Wymagania: BR-G3, NFR-48, NFR-10
 *
 * @param background wykonawca planowania poza wątkiem wołającym
 */
class FloorPlanImportInitializer(private val background: Executor = Dispatchers.Default.asExecutor()) :
    Initializer<Unit> {
    override fun create(context: Context) {
        val app = context.applicationContext
        background.execute { scheduleFloorPlanImport(app) }
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
