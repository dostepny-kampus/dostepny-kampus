/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.content.Context
import androidx.startup.Initializer
import androidx.work.WorkManagerInitializer
import io.github.dostepnykampus.core.data.room.scheduleFloorPlanImport

/** Planuje import planów podczas startu, po inicjalizacji WorkManagera. Wymagania: BR-G3, NFR-48 */
class FloorPlanImportInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        scheduleFloorPlanImport(context)
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = listOf(WorkManagerInitializer::class.java)
}
